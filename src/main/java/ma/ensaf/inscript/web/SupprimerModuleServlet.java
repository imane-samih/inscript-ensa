package ma.ensaf.inscript.web;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Donnees;

/**
 * Suppression d'un module : POST seulement (elle modifie les données), sous /admin/* donc
 * protégée par AdminFilter (R5). Se termine toujours par une redirection (Post/Redirect/Get).
 */
@WebServlet("/admin/modules/supprimer")
public class SupprimerModuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        String code = req.getParameter("code");

        String flash;
        if (code == null || moduleDao.findByCode(code) == null) {
            flash = "Module inconnu : " + code;
        } else if (!donnees.inscritsA(code).isEmpty()) {
            // Un module qui a des inscrits ne se supprime pas
            flash = code + " a des inscrits : suppression refusée";
        } else {
            moduleDao.delete(code);
            flash = code + " supprimé";
        }

        req.getSession().setAttribute("flash", flash);
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
    }
}
