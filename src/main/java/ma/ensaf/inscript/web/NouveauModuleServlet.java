package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.service.ControleModule;

/** Création d'un module (R5 : réservé à l'administrateur, via AdminFilter). */
@WebServlet("/admin/modules/nouveau")
public class NouveauModuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String VUE = "/WEB-INF/vues/formulaire-module.jsp";

    @Inject
    private ModuleDao moduleDao;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("titre", "Nouveau module");
        req.getRequestDispatcher(VUE).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String code = champ(req, "code");
        String intitule = champ(req, "intitule");
        String filiere = champ(req, "filiere");
        Integer semestre = entier(champ(req, "semestre"));
        Integer places = entier(champ(req, "places"));

        // TP 4 : les cinq contrôles sont partagés avec l'API REST (ControleModule)
        Map<String, String> erreurs = ControleModule.erreurs(code, intitule, filiere, semestre, places);
        if (!erreurs.containsKey("code") && moduleDao.findByCode(code) != null) {
            erreurs.put("code", "Le module " + code + " existe déjà");
        }

        if (!erreurs.isEmpty()) {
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

    /** Le nombre saisi, ou null s'il est absent ou illisible. */
    private static Integer entier(String texte) {
        try {
            return Integer.valueOf(texte);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
