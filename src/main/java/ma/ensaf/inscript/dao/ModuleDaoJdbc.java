package ma.ensaf.inscript.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.ensaf.inscript.model.Module;

/**
 * Implémentation JDBC de ModuleDao : la seule classe de l'application qui connaît SQL.
 * Règles suivies dans chaque méthode :
 *  - toujours un PreparedStatement, jamais de concaténation (pas d'injection SQL) ;
 *  - Connection, PreparedStatement et ResultSet ouverts dans un try-with-resources (toujours fermés) ;
 *  - SQLException traduite en DaoException.
 */
public class ModuleDaoJdbc implements ModuleDao {

    private static final String COLONNES = "SELECT code, intitule, filiere, semestre, places FROM module";

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public ModuleDaoJdbc(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
    }

    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    /** Une ligne du ResultSet devient un Module. */
    private static Module lire(ResultSet rs) throws SQLException {
        return new Module(
                rs.getString("code"),
                rs.getString("intitule"),
                rs.getString("filiere"),
                rs.getInt("semestre"),
                rs.getInt("places"));
    }

    @Override
    public List<Module> findAll() {
        String sql = COLONNES + " ORDER BY filiere, semestre, code";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Module> modules = new ArrayList<>();
            while (rs.next()) {
                modules.add(lire(rs));
            }
            return modules;
        } catch (SQLException e) {
            throw new DaoException("Lecture des modules impossible", e);
        }
    }

    @Override
    public List<Module> findByFiliere(String filiere) {
        String sql = COLONNES + " WHERE filiere = ? ORDER BY semestre, code";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, filiere);                       // jamais de concaténation
            try (ResultSet rs = ps.executeQuery()) {
                List<Module> modules = new ArrayList<>();
                while (rs.next()) {
                    modules.add(lire(rs));                  // une ligne -> un Module
                }
                return modules;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des modules impossible : " + filiere, e);
        }
    }

    @Override
    public Module findByCode(String code) {
        String sql = COLONNES + " WHERE code = ?";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;         // null si le module n'existe pas
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture du module impossible : " + code, e);
        }
    }

    @Override
    public void save(Module module) {
        String sql = "INSERT INTO module (code, intitule, filiere, semestre, places) VALUES (?, ?, ?, ?, ?)";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, module.getCode());
            ps.setString(2, module.getIntitule());
            ps.setString(3, module.getFiliere());
            ps.setInt(4, module.getSemestre());
            ps.setInt(5, module.getPlaces());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Création du module impossible : " + module.getCode(), e);
        }
    }

    @Override
    public void delete(String code) {
        String sql = "DELETE FROM module WHERE code = ?";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Suppression du module impossible : " + code, e);
        }
    }

    /**
     * R3, vérifiée par la base : le test « il reste une place » et le retrait de la place
     * sont dans la MÊME instruction SQL. MySQL exécute un UPDATE sur une ligne de façon atomique
     * (la ligne est verrouillée pendant la mise à jour) : deux appels simultanés ne peuvent pas
     * prendre la même dernière place. Plus besoin de synchronized.
     */
    @Override
    public boolean prendrePlace(String code) {
        String sql = "UPDATE module SET places = places - 1 WHERE code = ? AND places > 0";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, code);
            return ps.executeUpdate() == 1;   // 1 ligne modifiée : place prise ; 0 : complet (ou inconnu)
        } catch (SQLException e) {
            throw new DaoException("Prise de place impossible : " + code, e);
        }
    }
}
