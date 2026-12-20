package ma.ensaf.inscript.web;

import java.io.IOException;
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

    private static final String VUE = "/WEB-INF/vues/connexion.jsp";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("titre", "Connexion");
        req.getRequestDispatcher(VUE).forward(req, resp);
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
            // Formulaire en erreur : la vue est réaffichée directement, l'identifiant est conservé (${param.identifiant})
            req.setAttribute("titre", "Connexion");
            req.setAttribute("erreur", "CNE ou mot de passe incorrect");
            req.getRequestDispatcher(VUE).forward(req, resp);
            return;
        }

        // On jette l'ancienne session (et son panier), puis un identifiant neuf après l'authentification
        HttpSession ancienne = req.getSession(false);
        if (ancienne != null) {
            ancienne.invalidate();
        }
        HttpSession session = req.getSession();
        req.changeSessionId();

        if (admin) {
            session.setAttribute("role", "admin");
            resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
            return;
        }

        session.setAttribute("cne", identifiant);           // PresenceListener : +1
        session.setAttribute("role", "etudiant");
        session.setAttribute("panier", new ArrayList<String>());
        resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
    }
}
