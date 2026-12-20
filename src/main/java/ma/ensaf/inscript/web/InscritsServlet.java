package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Etudiant;
import ma.ensaf.inscript.model.Module;

/** Situation 4 : page d'administration, protégée par AdminFilter (R5). */
@WebServlet("/admin/inscrits")
public class InscritsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        String ctx = req.getContextPath();
        String code = req.getParameter("code");

        if (code != null && !code.isBlank()) {
            code = code.trim();
            Module m = donnees.module(code);
            if (m == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
                return;
            }
            PrintWriter out = Page.debut(req, resp, "Inscrits à " + m.getCode() + " - " + m.getIntitule());
            List<Etudiant> inscrits = donnees.inscritsA(code);
            out.println("<p>" + inscrits.size() + " inscrit(s), " + m.getPlaces() + " place(s) restante(s).</p>");
            out.println("<ul>");
            for (Etudiant e : inscrits) {
                out.println("<li>" + Html.echapper(e.getCne()) + " - " + Html.echapper(e.getPrenom())
                        + " " + Html.echapper(e.getNom()) + "</li>");
            }
            out.println("</ul>");
            out.println("<p><a href='" + ctx + "/admin/inscrits'>Retour à la liste</a></p>");
            Page.fin(req, resp);
            return;
        }

        PrintWriter out = Page.debut(req, resp, "Administration : inscrits par module");
        out.println("<table border='1'>");
        out.println("<tr><th>Module</th><th>Intitulé</th><th>Inscrits</th><th>Places restantes</th></tr>");
        for (Module m : donnees.modules()) {
            out.println("<tr><td><a href='" + ctx + "/admin/inscrits?code=" + Html.echapper(m.getCode()) + "'>"
                    + Html.echapper(m.getCode()) + "</a></td>"
                    + "<td>" + Html.echapper(m.getIntitule()) + "</td>"
                    + "<td>" + donnees.inscritsA(m.getCode()).size() + "</td>"
                    + "<td>" + m.getPlaces() + "</td></tr>");
        }
        out.println("</table>");

        boolean maintenance = Boolean.TRUE.equals(getServletContext().getAttribute("maintenance"));
        out.println("<form action='" + ctx + "/admin/maintenance' method='post'>"
                + "<p>Maintenance : <strong>" + (maintenance ? "activée" : "désactivée") + "</strong> "
                + "<input type='submit' value='" + (maintenance ? "Désactiver" : "Activer") + " la maintenance'>"
                + "</p></form>");

        Page.fin(req, resp);
    }
}
