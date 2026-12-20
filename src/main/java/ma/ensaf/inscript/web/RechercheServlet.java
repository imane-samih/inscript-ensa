package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String q = req.getParameter("q");

        // 1. q absent ou vide : redirection
        if (q == null || q.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/modules");
            return;
        }

        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        String recherche = q.trim().toLowerCase();
        List<Module> trouves = new ArrayList<>();
        for (Module m : moduleDao.findAll()) {
            if (m.getCode().toLowerCase().contains(recherche)
                    || m.getIntitule().toLowerCase().contains(recherche)) {
                trouves.add(m);
            }
        }

        // 2. Un seul résultat : forward vers sa fiche
        if (trouves.size() == 1) {
            req.getRequestDispatcher("/modules/" + trouves.get(0).getCode()).forward(req, resp);
            return;
        }

        // 3. Aucun : message dans un attribut de requête, conservé par le forward
        if (trouves.isEmpty()) {
            req.setAttribute("message", "Aucun module ne correspond à « " + q.trim() + " »");
            req.getRequestDispatcher("/modules").forward(req, resp);
            return;
        }

        // 4. Plusieurs : la vue des résultats
        req.setAttribute("titre", "Résultats pour « " + q.trim() + " »");
        req.setAttribute("q", q.trim());
        req.setAttribute("modules", trouves);
        req.getRequestDispatcher("/WEB-INF/vues/resultats.jsp").forward(req, resp);
    }
}
