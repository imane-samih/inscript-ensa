package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Module;

/**
 * Situation 1 : une seule servlet pour /modules (la liste) et /modules/CODE (le détail).
 * Seul doGet est écrit : un POST reçoit 405 de HttpServlet (Q1.4).
 */
@WebServlet({"/modules", "/modules/*"})
public class ModulesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String COOKIE_FILIERE = "derniereFiliere";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        String pathInfo = req.getPathInfo();

        if (pathInfo == null || pathInfo.equals("/")) {
            afficherListe(req, resp, donnees);
        } else {
            afficherDetail(req, resp, donnees, pathInfo.substring(1));
        }
    }

    private void afficherListe(HttpServletRequest req, HttpServletResponse resp, Donnees donnees)
            throws ServletException, IOException {

        String filiere = req.getParameter("filiere");

        if ("toutes".equals(filiere)) {
            // ?filiere=toutes : on oublie la dernière filière (cookie supprimé).
            supprimerCookie(req, resp);
            filiere = null;
        } else if (filiere != null && !filiere.isBlank()) {
            filiere = filiere.trim();
            // On VALIDE d'abord : une filière inconnue ne doit jamais être mémorisée,
            // sinon /modules répondrait 404 à chaque visite pendant 30 jours.
            if (!donnees.filiereExiste(filiere)) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Filière inconnue : " + filiere);
                return; // Q1.3 : sans ce return, la suite s'exécuterait quand même
            }
            Cookie c = new Cookie(COOKIE_FILIERE, filiere);
            c.setMaxAge(30 * 24 * 60 * 60); // 30 jours
            c.setHttpOnly(true);
            c.setPath(req.getContextPath());
            resp.addCookie(c);
        } else {
            // Pas de paramètre : on relit la dernière filière choisie.
            filiere = lireCookie(req);
            if (filiere != null && !donnees.filiereExiste(filiere)) {
                // Cookie modifié à la main ou ancien : on l'ignore et on l'efface.
                supprimerCookie(req, resp);
                filiere = null;
            }
        }

        List<Module> liste = (filiere != null) ? donnees.modulesDe(filiere) : donnees.modules();
        String titre = (filiere != null) ? "Catalogue des modules " + filiere : "Catalogue des modules";

        PrintWriter out = Page.debut(req, resp, titre);

        // Message transmis par RechercheServlet (attribut de requête + forward).
        String message = (String) req.getAttribute("message");
        if (message != null) {
            out.println("<p style='color:red; font-weight:bold;'>" + Html.echapper(message) + "</p>");
        }

        String ctx = req.getContextPath();
        out.println("<p>Filière : <a href='" + ctx + "/modules?filiere=GI'>GI</a> | "
                + "<a href='" + ctx + "/modules?filiere=GM'>GM</a> | "
                + "<a href='" + ctx + "/modules?filiere=toutes'>toutes</a></p>");

        out.println("<table border='1'>");
        out.println("<tr><th>Code</th><th>Intitulé</th><th>Filière</th><th>Semestre</th><th>Places</th></tr>");
        for (Module m : liste) {
            out.println("<tr>"
                    + "<td><a href='" + ctx + "/modules/" + Html.echapper(m.getCode()) + "'>"
                    + Html.echapper(m.getCode()) + "</a></td>"
                    + "<td>" + Html.echapper(m.getIntitule()) + "</td>"
                    + "<td>" + Html.echapper(m.getFiliere()) + "</td>"
                    + "<td>" + m.getSemestre() + "</td>"
                    + "<td>" + (m.isComplet() ? "complet" : m.getPlaces()) + "</td>"
                    + "</tr>");
        }
        out.println("</table>");

        Page.fin(req, resp);
    }

    private void afficherDetail(HttpServletRequest req, HttpServletResponse resp, Donnees donnees, String code)
            throws ServletException, IOException {

        Module m = donnees.module(code);
        if (m == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
            return;
        }

        PrintWriter out = Page.debut(req, resp, m.getCode() + " - " + m.getIntitule());
        out.println("<p>Filière : " + Html.echapper(m.getFiliere()) + "</p>");
        out.println("<p>Semestre : " + m.getSemestre() + "</p>");
        out.println("<p>Places : " + (m.isComplet() ? "complet" : m.getPlaces()) + "</p>");

        // Bouton visible seulement pour un étudiant connecté et un module non complet (R3).
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("cne") != null && !m.isComplet()) {
            out.println("<form action='" + req.getContextPath() + "/etudiant/panier' method='post'>");
            out.println("<input type='hidden' name='action' value='ajouter'>");
            out.println("<input type='hidden' name='code' value='" + Html.echapper(m.getCode()) + "'>");
            out.println("<input type='submit' value='Ajouter à mon panier'>");
            out.println("</form>");
        }
        out.println("<p><a href='" + req.getContextPath() + "/modules'>Retour au catalogue</a></p>");

        Page.fin(req, resp);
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
        c.setMaxAge(0); // âge 0 = le navigateur supprime le cookie
        c.setHttpOnly(true);
        c.setPath(req.getContextPath()); // même chemin que lors de la création
        resp.addCookie(c);
    }
}
