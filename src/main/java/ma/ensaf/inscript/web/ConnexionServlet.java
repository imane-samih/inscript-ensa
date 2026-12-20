package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.model.Donnees;

@WebServlet("/connexion")
public class ConnexionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        afficherFormulaire(req, resp, "", null);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");

        String identifiant = req.getParameter("identifiant");
        String motDePasse = req.getParameter("motDePasse");
        if (identifiant != null) {
            identifiant = identifiant.trim();
        }

        boolean admin = donnees.estAdmin(identifiant, motDePasse);
        boolean etudiant = !admin && donnees.connecter(identifiant, motDePasse);

        if (!admin && !etudiant) {
            // Formulaire en erreur : réaffiché directement, sans redirection.
            afficherFormulaire(req, resp, identifiant, "CNE ou mot de passe incorrect");
            return;
        }

        // E2 : changeSessionId() change l'IDENTIFIANT de la session mais garde son CONTENU.
        // Si Salma était connectée dans ce navigateur, Hajar hériterait de son panier.
        // On jette donc l'ancienne session (et tout ce qu'elle contient) avant de connecter.
        HttpSession ancienne = req.getSession(false);
        if (ancienne != null) {
            ancienne.invalidate();
        }
        HttpSession session = req.getSession(); // nouvelle session, vide
        // Q3.1 : un identifiant neuf après l'authentification empêche la fixation de session
        // (un attaquant qui aurait imposé son JSESSIONID avant la connexion ne peut plus l'utiliser).
        req.changeSessionId();

        if (admin) {
            session.setAttribute("role", "admin");
            resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
            return;
        }

        session.setAttribute("cne", identifiant);           // déclenche PresenceListener (+1)
        session.setAttribute("role", "etudiant");
        session.setAttribute("panier", new ArrayList<String>());
        resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
    }

    private void afficherFormulaire(HttpServletRequest req, HttpServletResponse resp,
            String identifiant, String erreur) throws ServletException, IOException {

        PrintWriter out = Page.debut(req, resp, "Connexion");

        if (erreur != null) {
            out.println("<p style='color:red; font-weight:bold;'>" + Html.echapper(erreur) + "</p>");
        }

        out.println("<form action='" + req.getContextPath() + "/connexion' method='post'>");
        out.println("<p><label>Identifiant (CNE ou admin) : <input type='text' name='identifiant' value='"
                + Html.echapper(identifiant) + "'></label></p>");
        out.println("<p><label>Mot de passe : <input type='password' name='motDePasse'></label></p>");
        out.println("<p><input type='submit' value='Se connecter'></p>");
        out.println("</form>");

        Page.fin(req, resp);
    }
}
