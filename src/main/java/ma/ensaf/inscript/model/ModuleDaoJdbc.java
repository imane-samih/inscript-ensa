package ma.ensaf.inscript.model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ModuleDaoJdbc implements ModuleDao {

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public ModuleDaoJdbc(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Pilote MySQL introuvable dans le classpath", e);
        }
    }

    private Connection getConnexion() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    private Module map(ResultSet rs) throws SQLException {
        return new Module(
            rs.getString("code"),
            rs.getString("intitule"),
            rs.getString("filiere"),
            rs.getInt("semestre"),
            rs.getInt("places")
        );
    }

    @Override
    public List<Module> tous() throws DaoException {
        List<Module> res = new ArrayList<>();
        String sql = "SELECT code, intitule, filiere, semestre, places FROM module ORDER BY code";
        try (Connection c = getConnexion();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                res.add(map(rs));
            }
            return res;
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire les modules", e);
        }
    }

    @Override
    public List<Module> parFiliere(String filiere) throws DaoException {
        List<Module> res = new ArrayList<>();
        String sql = "SELECT code, intitule, filiere, semestre, places FROM module WHERE UPPER(filiere) = UPPER(?) ORDER BY code";
        try (Connection c = getConnexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, filiere);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(map(rs));
                }
            }
            return res;
        } catch (SQLException e) {
            throw new DaoException("Impossible de filtrer par filière : " + filiere, e);
        }
    }

    @Override
    public Module parCode(String code) throws DaoException {
        String sql = "SELECT code, intitule, filiere, semestre, places FROM module WHERE code = ?";
        try (Connection c = getConnexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire le module : " + code, e);
        }
    }

    @Override
    public void ajouter(Module module) throws DaoException {
        String sql = "INSERT INTO module(code, intitule, filiere, semestre, places) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = getConnexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, module.getCode());
            ps.setString(2, module.getIntitule());
            ps.setString(3, module.getFiliere());
            ps.setInt(4, module.getSemestre());
            ps.setInt(5, module.getPlaces());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Impossible d'ajouter le module : " + module.getCode(), e);
        }
    }

    @Override
    public void supprimer(String code) throws DaoException {
        String sql = "DELETE FROM module WHERE code = ?";
        try (Connection c = getConnexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Impossible de supprimer le module : " + code, e);
        }
    }
}
