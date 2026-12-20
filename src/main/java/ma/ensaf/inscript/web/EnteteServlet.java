package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Fragment : début du document, menu et titre. Inclus par Page.debut. */
@WebServlet("/fragments/entete")
public class EnteteServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ecrire(req, resp);
    }

    // E6 : pendant un include, la méthode reste celle de la requête d'origine.
    // Une page produite pendant un POST (connexion ratée, formulaire en erreur)
    // appelle donc doPost du fragment : sans lui, HttpServlet répondrait 405
    // (ignoré pendant un include) et l'en-tête disparaîtrait.
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ecrire(req, resp);
    }

    private void ecrire(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // Un fragment n'est pas une page : ouvert directement, il répond 404.
        if (req.getDispatcherType() != DispatcherType.INCLUDE) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        PrintWriter out = resp.getWriter();
        String ctx = req.getContextPath();
        String titre = (String) req.getAttribute("titre");
        if (titre == null) {
            titre = "Inscript'ENSA";
        }

        // Q3.4 : getSession(false) ne crée pas de session pour un simple visiteur.
        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        String role = (session != null) ? (String) session.getAttribute("role") : null;

        out.println("<!DOCTYPE html>");
        out.println("<html lang='fr'><head><meta charset='UTF-8'>");
        out.println("<title>" + Html.echapper(titre) + " - Inscript'ENSA</title>");
        out.println("</head><body>");

        out.println("<nav style='border-bottom:1px solid #ccc; padding-bottom:8px;'>");
        out.println("<a href='" + ctx + "/modules'>Catalogue</a> | ");
        out.println("<form action='" + ctx + "/recherche' method='get' style='display:inline;'>");
        out.println("<input type='text' name='q' placeholder='Code ou intitulé'> ");
        out.println("<input type='submit' value='Rechercher'>");
        out.println("</form> | ");

        if (cne != null) {
            out.println("<a href='" + ctx + "/etudiant/dossier'>Mon dossier</a> | ");
            out.println("<a href='" + ctx + "/etudiant/panier'>Mon panier</a> | ");
            out.println("<form action='" + ctx + "/deconnexion' method='post' style='display:inline;'>");
            out.println("<input type='submit' value='Déconnexion (" + Html.echapper(cne) + ")'>");
            out.println("</form>");
        } else if ("admin".equals(role)) {
            out.println("<a href='" + ctx + "/admin/inscrits'>Administration</a> | ");
            out.println("<a href='" + ctx + "/admin/modules/nouveau'>Nouveau module</a> | ");
            out.println("<form action='" + ctx + "/deconnexion' method='post' style='display:inline;'>");
            out.println("<input type='submit' value='Déconnexion (admin)'>");
            out.println("</form>");
        } else {
            out.println("<a href='" + ctx + "/connexion'>Connexion</a>");
        }
        out.println("</nav>");

        out.println("<h1>" + Html.echapper(titre) + "</h1>");
    }
}
