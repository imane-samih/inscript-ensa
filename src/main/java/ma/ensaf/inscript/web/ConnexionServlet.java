package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.service.InscriptionService;

@WebServlet("/connexion")
public class ConnexionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String VUE = "/WEB-INF/vues/connexion.jsp";

    @Inject
    private InscriptionService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("titre", "Connexion");
        req.getRequestDispatcher(VUE).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String identifiant = req.getParameter("identifiant");
        String motDePasse = req.getParameter("motDePasse");
        if (identifiant != null) {
            identifiant = identifiant.trim();
        }

        // Le compte admin est vérifié ici, avec un mot de passe lu dans web.xml (au TP 4, le serveur s'en chargera).
        // Les étudiants sont vérifiés par le service, dans la base.
        boolean admin = "admin".equals(identifiant)
                && motDePasse != null
                && motDePasse.equals(getServletContext().getInitParameter("admin.motDePasse"));
        boolean etudiant = !admin && service.authentifier(identifiant, motDePasse) != null;

        if (!admin && !etudiant) {
            req.setAttribute("titre", "Connexion");
            req.setAttribute("erreur", "CNE ou mot de passe incorrect");
            req.getRequestDispatcher(VUE).forward(req, resp);
            return;
        }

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
