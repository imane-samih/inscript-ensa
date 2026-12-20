package ma.ensaf.inscript.web;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Module;

/**
 * Contrôleur du catalogue : /modules (la liste) et /modules/CODE (le détail).
 * Lit la requête, appelle le DAO, dépose des attributs, puis forward vers une vue.
 */
@WebServlet({"/modules", "/modules/*"})
public class ModulesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String COOKIE_FILIERE = "derniereFiliere";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            afficherListe(req, resp);
        } else {
            afficherDetail(req, resp, pathInfo.substring(1));
        }
    }

    private void afficherListe(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        String filiere = req.getParameter("filiere");

        if ("toutes".equals(filiere)) {
            supprimerCookie(req, resp);
            filiere = null;
        } else if (filiere != null && !filiere.isBlank()) {
            filiere = filiere.trim();
            if (!donnees.filiereExiste(filiere)) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Filière inconnue : " + filiere);
                return;
            }
            Cookie c = new Cookie(COOKIE_FILIERE, filiere);
            c.setMaxAge(30 * 24 * 60 * 60);
            c.setHttpOnly(true);
            c.setPath(req.getContextPath());
            resp.addCookie(c);
        } else {
            filiere = lireCookie(req);
            if (filiere != null && !donnees.filiereExiste(filiere)) {
                supprimerCookie(req, resp);
                filiere = null;
            }
        }

        // MVC : la servlet prépare les données, la vue les affiche
        req.setAttribute("titre", (filiere != null) ? "Catalogue des modules " + filiere : "Catalogue des modules");
        req.setAttribute("filiere", filiere);
        req.setAttribute("modules", (filiere != null) ? moduleDao.findByFiliere(filiere) : moduleDao.findAll());
        // L'attribut « message » éventuel (posé par RechercheServlet) est déjà dans la requête.
        req.getRequestDispatcher("/WEB-INF/vues/modules.jsp").forward(req, resp);
    }

    private void afficherDetail(HttpServletRequest req, HttpServletResponse resp, String code)
            throws ServletException, IOException {

        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        Module m = moduleDao.findByCode(code);
        if (m == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
            return;
        }
        req.setAttribute("titre", m.getCode() + " - " + m.getIntitule());
        req.setAttribute("module", m);
        req.getRequestDispatcher("/WEB-INF/vues/module.jsp").forward(req, resp);
    }

    private String lireCookie(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (COOKIE_FILIERE.equals(c.getName())) {
                    return c.getValue();
                }
            }
        }
        return null;
    }

    private void supprimerCookie(HttpServletRequest req, HttpServletResponse resp) {
        Cookie c = new Cookie(COOKIE_FILIERE, "");
        c.setMaxAge(0);
        c.setHttpOnly(true);
        c.setPath(req.getContextPath());
        resp.addCookie(c);
    }
}
