package ma.ensaf.inscript.web;

import java.io.IOException;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.service.InscriptionService;

/** Suppression d'un module : POST, sous /admin/* (R5), puis redirection avec un message flash. */
@WebServlet("/admin/modules/supprimer")
public class SupprimerModuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private ModuleDao moduleDao;

    @Inject
    private InscriptionService service;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String code = req.getParameter("code");

        String flash;
        if (code == null || moduleDao.findByCode(code) == null) {
            flash = "Module inconnu : " + code;
        } else if (!service.inscritsA(code).isEmpty()) {
            flash = code + " a des inscrits : suppression refusée";
        } else {
            moduleDao.delete(code);
            flash = code + " supprimé";
        }

        req.getSession().setAttribute("flash", flash);
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
    }
}
