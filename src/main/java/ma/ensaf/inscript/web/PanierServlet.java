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
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.InscriptionRefusee;
import ma.ensaf.inscript.model.Module;

/**
 * Situation 3 : le panier (List<String> de codes) rangé dans la session.
 * Situation 5 : loadOnStartup = 1, la servlet est créée au démarrage de l'application.
 *
 * Q5.3 : une servlet n'a qu'UNE instance, partagée par tous les threads. Elle ne doit donc
 * avoir aucun attribut d'instance qui dépende de la requête (pas de « cneCourant »).
 */
@WebServlet(urlPatterns = "/etudiant/panier", loadOnStartup = 1)
public class PanierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    public void init() throws ServletException {
        System.out.println(">>> PanierServlet.init()");
    }

    @Override
    public void destroy() {
        System.out.println(">>> PanierServlet.destroy()");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("cne") == null) {
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }
        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        List<String> panier = panier(session);

        PrintWriter out = Page.debut(req, resp, "Mon panier");

        if (panier.isEmpty()) {
            out.println("<p>Votre panier est vide.</p>");
        } else {
            String action = req.getContextPath() + "/etudiant/panier";
            out.println("<ul>");
            for (String code : panier) {
                Module m = donnees.module(code);
                String intitule = (m != null) ? m.getIntitule() : "";
                out.println("<li>" + Html.echapper(code) + " - " + Html.echapper(intitule)
                        + " <form action='" + action + "' method='post' style='display:inline;'>"
                        + "<input type='hidden' name='action' value='retirer'>"
                        + "<input type='hidden' name='code' value='" + Html.echapper(code) + "'>"
                        + "<input type='submit' value='Retirer'></form></li>");
            }
            out.println("</ul>");
            out.println("<form action='" + action + "' method='post'>"
                    + "<input type='hidden' name='action' value='valider'>"
                    + "<input type='submit' value='Valider'></form>");
        }

        Page.fin(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) {
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }
        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        List<String> panier = panier(session);

        String action = req.getParameter("action");
        String code = req.getParameter("code");

        if ("ajouter".equals(action) && code != null && donnees.module(code) != null) {
            if (!panier.contains(code)) {
                panier.add(code);
            }
        } else if ("retirer".equals(action) && code != null) {
            panier.remove(code);
        } else if ("valider".equals(action)) {
            int validees = 0;
            List<String> refus = new ArrayList<>();
            for (String c : panier) {
                try {
                    donnees.inscrire(cne, c); // R1, R2, R3 vérifiées dans Donnees
                    validees++;
                } catch (InscriptionRefusee e) {
                    refus.add(e.getMessage()); // un refus n'arrête pas les autres
                }
            }
            panier.clear();

            String flash = validees + " inscription(s) validée(s).";
            if (!refus.isEmpty()) {
                flash += " Refusées : " + String.join(" ; ", refus);
            }
            session.setAttribute("flash", flash);

            // Post/Redirect/Get : F5 sur le dossier ne renvoie qu'un GET, jamais la validation.
            resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
            return;
        }

        // Chaque POST se termine par une redirection.
        resp.sendRedirect(req.getContextPath() + "/etudiant/panier");
    }

    @SuppressWarnings("unchecked")
    private List<String> panier(HttpSession session) {
        List<String> panier = (List<String>) session.getAttribute("panier");
        if (panier == null) {
            panier = new ArrayList<>();
            session.setAttribute("panier", panier);
        }
        return panier;
    }
}
