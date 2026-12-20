package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.model.Etudiant;
import ma.ensaf.inscript.service.InscriptionService;

/** Le dossier de l'étudiant connecté, lu dans la base par le service. R6 : le CNE vient de la session. */
@WebServlet("/etudiant/dossier")
public class DossierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private InscriptionService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);   // TP 4 : réservé aux étudiants (contrainte de web.xml)
            return;
        }

        Etudiant etudiant = service.etudiant(cne);

        Object flash = session.getAttribute("flash");
        session.removeAttribute("flash");

        @SuppressWarnings("unchecked")
        List<String> panier = (List<String>) session.getAttribute("panier");
        AtomicInteger connectes = (AtomicInteger) getServletContext().getAttribute("connectes");

        req.setAttribute("titre", "Dossier de " + etudiant.getPrenom() + " " + etudiant.getNom());
        req.setAttribute("etudiant", etudiant);
        req.setAttribute("inscriptions", service.inscriptionsDe(cne));
        req.setAttribute("semestres", service.semestresDe(etudiant.getFiliere()));
        req.setAttribute("flash", flash);
        req.setAttribute("tailleMonPanier", (panier != null) ? panier.size() : 0);
        req.setAttribute("connectes", (connectes != null) ? connectes.get() : 0);
        req.getRequestDispatcher("/WEB-INF/vues/dossier.jsp").forward(req, resp);
    }
}
