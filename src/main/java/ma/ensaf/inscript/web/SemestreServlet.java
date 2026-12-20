package ma.ensaf.inscript.web;

import java.io.IOException;

import jakarta.ejb.EJBException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.service.InscriptionException;
import ma.ensaf.inscript.service.InscriptionService;

/** R4 : « S'inscrire à tout le semestre ». POST, puis message flash et redirection vers le dossier. */
@WebServlet("/etudiant/semestre")
public class SemestreServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private InscriptionService service;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);   // TP 4 : réservé aux étudiants (contrainte de web.xml)
            return;
        }

        String flash;
        try {
            int semestre = Integer.parseInt(req.getParameter("semestre"));
            int n = service.inscrireAuSemestre(cne, semestre);       // une transaction : tout ou rien
            flash = n + " inscription(s) au semestre " + semestre;
        } catch (NumberFormatException e) {
            flash = "Semestre invalide";
        } catch (InscriptionException e) {
            flash = e.getMessage();                                  // le refus, et rien n'a été gardé
        } catch (EJBException e) {
            log("Inscription de " + cne + " au semestre annulée par le conteneur", e);
            flash = "Un module de ce semestre vient d'être modifié par une autre inscription : réessayez";
        }
        session.setAttribute("flash", flash);
        resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
    }
}
