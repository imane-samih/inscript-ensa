package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Module;

/** Création d'un module (R5 : réservé à l'administrateur, via AdminFilter). */
@WebServlet("/admin/modules/nouveau")
public class NouveauModuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String VUE = "/WEB-INF/vues/formulaire-module.jsp";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("titre", "Nouveau module");
        req.getRequestDispatcher(VUE).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        Map<String, String> erreurs = new HashMap<>();    // champ -> message

        String code = champ(req, "code");
        if (!code.matches("[A-Z][0-9]{3}")) {
            erreurs.put("code", "Une lettre majuscule et trois chiffres (ex. M231)");
        } else if (moduleDao.findByCode(code) != null) {   // unicité vérifiée dans la base
            erreurs.put("code", "Le module " + code + " existe déjà");
        }

        String intitule = champ(req, "intitule");
        if (intitule.isEmpty()) {
            erreurs.put("intitule", "L'intitulé est obligatoire");
        }

        String filiere = champ(req, "filiere");
        if (!donnees.filiereExiste(filiere)) {
            erreurs.put("filiere", "GI ou GM");
        }

        int semestre = entier(champ(req, "semestre"));
        if (semestre < 1 || semestre > 10) {
            erreurs.put("semestre", "Un nombre de 1 à 10");
        }

        int places = entier(champ(req, "places"));
        if (places < 0) {
            erreurs.put("places", "Un nombre positif ou nul");
        }

        if (!erreurs.isEmpty()) {
            // Formulaire en erreur : la vue réaffiche les valeurs saisies (${param.code}...)
            // et un message sous chaque champ (${erreurs.code}...)
            req.setAttribute("titre", "Nouveau module");
            req.setAttribute("erreurs", erreurs);
            req.getRequestDispatcher(VUE).forward(req, resp);
            return;
        }

        moduleDao.save(new Module(code, intitule, filiere, semestre, places));
        resp.sendRedirect(req.getContextPath() + "/modules/" + code);
    }

    private static String champ(HttpServletRequest req, String nom) {
        String v = req.getParameter(nom);
        return (v == null) ? "" : v.trim();
    }

    /** Entier lu dans le texte, ou -1 s'il n'en est pas un (donc toujours refusé). */
    private static int entier(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
