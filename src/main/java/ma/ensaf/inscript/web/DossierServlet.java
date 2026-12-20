package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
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
import ma.ensaf.inscript.model.Module;

/**
 * Situation 3 : le dossier de l'étudiant connecté.
 * R6 : l'étudiant ne voit que SON dossier, car le CNE vient de la session, jamais de l'URL.
 * La présence du cne en session est garantie par AuthFilter (/etudiant/*).
 */
@WebServlet("/etudiant/dossier")
public class DossierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) { // défense en profondeur, si le filtre était retiré
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        Etudiant etudiant = donnees.etudiant(cne);

        PrintWriter out = Page.debut(req, resp,
                "Dossier de " + etudiant.getPrenom() + " " + etudiant.getNom());

        // Message « flash » : affiché une fois, puis effacé.
        String flash = (String) session.getAttribute("flash");
        if (flash != null) {
            out.println("<p style='font-weight:bold; background:#eef; padding:6px;'>" + Html.echapper(flash) + "</p>");
            session.removeAttribute("flash");
        }

        out.println("<p>CNE " + Html.echapper(etudiant.getCne())
                + ", filière " + Html.echapper(etudiant.getFiliere()) + "</p>");

        List<Module> inscriptions = donnees.inscriptionsDe(cne);
        out.println("<h2>Inscriptions (" + inscriptions.size() + ")</h2>");
        out.println("<ul>");
        for (Module m : inscriptions) {
            out.println("<li>" + Html.echapper(m.getCode()) + " - " + Html.echapper(m.getIntitule())
                    + " (semestre " + m.getSemestre() + ")</li>");
        }
        out.println("</ul>");

        @SuppressWarnings("unchecked")
        List<String> panier = (List<String>) session.getAttribute("panier");
        int nbPanier = (panier != null) ? panier.size() : 0;

        AtomicInteger connectes = (AtomicInteger) getServletContext().getAttribute("connectes");
        int nbConnectes = (connectes != null) ? connectes.get() : 0;

        out.println("<p>Panier : " + nbPanier + " module(s). Étudiants connectés : " + nbConnectes + "</p>");
        out.println("<p style='color:#666; font-size:0.9em;'>Session " + Html.echapper(session.getId())
                + ", expire après " + session.getMaxInactiveInterval() + " s d'inactivité</p>");

        Page.fin(req, resp);
    }
}
