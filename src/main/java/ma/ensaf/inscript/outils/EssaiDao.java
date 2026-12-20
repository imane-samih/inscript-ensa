package ma.ensaf.inscript.outils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import ma.ensaf.inscript.dao.DaoException;
import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.dao.ModuleDaoJdbc;
import ma.ensaf.inscript.model.Module;

/**
 * Essai du DAO sans Tomcat (clic droit > Run As > Java Application).
 * Argument facultatif : un mot de passe, pour essayer un mot de passe faux.
 */
public class EssaiDao {

    private static final String URL = "jdbc:mysql://localhost:3306/inscript_ensa";
    private static final String UTILISATEUR = "inscript";

    public static void main(String[] args) {
        String motDePasse = args.length > 0 ? args[0] : "inscript2026";
        ModuleDao dao = new ModuleDaoJdbc(URL, UTILISATEUR, motDePasse);

        try {
            System.out.println("findByFiliere(\"GI\") :");
            for (Module m : dao.findByFiliere("GI")) {
                System.out.println("  " + texte(m));
            }
            System.out.println("findByCode(\"M233\") : " + texte(dao.findByCode("M233")));
            System.out.println("findByCode(\"Z999\") : " + texte(dao.findByCode("Z999")));

            // Étape 6 : l'injection SQL
            String attaque = "GI' OR '1'='1";
            System.out.println();
            System.out.println("PreparedStatement, findByFiliere(\"" + attaque + "\") : "
                    + dao.findByFiliere(attaque).size() + " module(s)");
            List<Module> pirates = findByFiliereConcatene(motDePasse, attaque);
            System.out.println("Statement concaténé, avec \"" + attaque + "\" : " + pirates.size() + " module(s)");
            for (Module m : pirates) {
                System.out.println("  " + texte(m));
            }
        } catch (DaoException e) {
            System.out.println("DaoException : " + e.getMessage());
            System.out.println("  cause : " + e.getCause());
        }
    }

    private static String texte(Module m) {
        if (m == null) {
            return "null";
        }
        return m.getCode() + " | " + m.getIntitule() + " | " + m.getFiliere()
                + " | S" + m.getSemestre() + " | " + m.getPlaces() + " place(s)";
    }

    /**
     * VOLONTAIREMENT FAUTIVE, pour l'expérience de l'étape 6 seulement :
     * la valeur est collée dans le texte SQL. Ne jamais mettre ce code dans l'application.
     */
    private static List<Module> findByFiliereConcatene(String motDePasse, String filiere) {
        String sql = "SELECT code, intitule, filiere, semestre, places FROM module"
                + " WHERE filiere = '" + filiere + "'";
        try (Connection cx = DriverManager.getConnection(URL, UTILISATEUR, motDePasse);
             Statement st = cx.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            List<Module> modules = new ArrayList<>();
            while (rs.next()) {
                modules.add(new Module(rs.getString("code"), rs.getString("intitule"),
                        rs.getString("filiere"), rs.getInt("semestre"), rs.getInt("places")));
            }
            return modules;
        } catch (SQLException e) {
            throw new DaoException("Lecture concaténée impossible", e);
        }
    }
}
