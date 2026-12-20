package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Module;

/** Situation 2 : la recherche montre sendRedirect, forward et l'attribut de requête. */
@WebServlet("/recherche")
public class RechercheServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String q = req.getParameter("q");

        // 1. q absent ou vide : redirection (302, nouvelle requête, l'URL change).
        if (q == null || q.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/modules");
            return;
        }

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        String recherche = q.trim().toLowerCase();
        List<Module> trouves = new ArrayList<>();
        for (Module m : donnees.modules()) {
            if (m.getCode().toLowerCase().contains(recherche)
                    || m.getIntitule().toLowerCase().contains(recherche)) {
                trouves.add(m);
            }
        }

        // 2. Un seul résultat : forward (côté serveur, l'URL du navigateur ne change pas).
        if (trouves.size() == 1) {
            req.getRequestDispatcher("/modules/" + trouves.get(0).getCode()).forward(req, resp);
            return;
        }

        // 3. Aucun : le message voyage dans un attribut de REQUÊTE, conservé par le forward
        //    (il serait perdu avec un sendRedirect : E3).
        if (trouves.isEmpty()) {
            req.setAttribute("message", "Aucun module ne correspond à « " + q.trim() + " »");
            req.getRequestDispatcher("/modules").forward(req, resp);
            return;
        }

        // 4. Plusieurs : une page de résultats.
        PrintWriter out = Page.debut(req, resp, "Résultats pour « " + q.trim() + " »");
        out.println("<ul>");
        for (Module m : trouves) {
            out.println("<li><a href='" + req.getContextPath() + "/modules/" + Html.echapper(m.getCode()) + "'>"
                    + Html.echapper(m.getCode()) + " - " + Html.echapper(m.getIntitule()) + "</a></li>");
        }
        out.println("</ul>");
        Page.fin(req, resp);
    }
}
