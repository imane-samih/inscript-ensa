package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Module;

/** La recherche : sendRedirect, forward et attribut de requête (TP 1), avec une vue JSP. */
@WebServlet("/recherche")
public class RechercheServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private ModuleDao moduleDao;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String q = req.getParameter("q");
        if (q == null || q.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/modules");
            return;
        }

        String recherche = q.trim().toLowerCase();
        List<Module> trouves = new ArrayList<>();
        for (Module m : moduleDao.findAll()) {
            if (m.getCode().toLowerCase().contains(recherche)
                    || m.getIntitule().toLowerCase().contains(recherche)) {
                trouves.add(m);
            }
        }

        if (trouves.size() == 1) {
            req.getRequestDispatcher("/modules/" + trouves.get(0).getCode()).forward(req, resp);
            return;
        }
        if (trouves.isEmpty()) {
            req.setAttribute("message", "Aucun module ne correspond à « " + q.trim() + " »");
            req.getRequestDispatcher("/modules").forward(req, resp);
            return;
        }
        req.setAttribute("titre", "Résultats pour « " + q.trim() + " »");
        req.setAttribute("q", q.trim());
        req.setAttribute("modules", trouves);
        req.getRequestDispatcher("/WEB-INF/vues/resultats.jsp").forward(req, resp);
    }
}
