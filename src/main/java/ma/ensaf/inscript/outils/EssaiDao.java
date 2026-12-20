package ma.ensaf.inscript.outils;

import java.util.List;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.model.ModuleDao;
import ma.ensaf.inscript.model.ModuleDaoJdbc;

public class EssaiDao {

    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/inscript_ensa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        String user = "root";
        String password = "";

        ModuleDao dao = new ModuleDaoJdbc(url, user, password);

        try {
            System.out.println("=== TOUS LES MODULES EN BDD ===");
            List<Module> tous = dao.tous();
            for (Module m : tous) {
                System.out.println(m.getCode() + " - " + m.getIntitule() + " (" + m.getPlaces() + " places)");
            }

            System.out.println("\n=== MODULES FILIÈRE GI ===");
            List<Module> gi = dao.parFiliere("GI");
            for (Module m : gi) {
                System.out.println(m.getCode() + " - " + m.getIntitule());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
