package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Etudiant;

/** Le dossier de l'étudiant connecté. R6 : le CNE vient de la session, jamais de l'URL. */
@WebServlet("/etudiant/dossier")
public class DossierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) {
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        Etudiant etudiant = donnees.etudiant(cne);

        // Message flash : lu dans la session, effacé, puis passé à la vue par la requête
        Object flash = session.getAttribute("flash");
        session.removeAttribute("flash");

        @SuppressWarnings("unchecked")
        List<String> panier = (List<String>) session.getAttribute("panier");
        AtomicInteger connectes = (AtomicInteger) getServletContext().getAttribute("connectes");

        req.setAttribute("titre", "Dossier de " + etudiant.getPrenom() + " " + etudiant.getNom());
        req.setAttribute("etudiant", etudiant);
        req.setAttribute("inscriptions", donnees.inscriptionsDe(cne));
        req.setAttribute("flash", flash);
        req.setAttribute("tailleMonPanier", (panier != null) ? panier.size() : 0);
        req.setAttribute("connectes", (connectes != null) ? connectes.get() : 0);
        req.getRequestDispatcher("/WEB-INF/vues/dossier.jsp").forward(req, resp);
    }
}
