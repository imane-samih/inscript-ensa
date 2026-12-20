package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.ejb.EJBException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.service.InscriptionException;
import ma.ensaf.inscript.service.InscriptionService;

/**
 * Le panier (List<String> de codes) rangé dans la session : la seule donnée qui reste en mémoire.
 * La validation appelle service.inscrire pour chaque code : un appel, une transaction.
 */
@WebServlet(urlPatterns = "/etudiant/panier", loadOnStartup = 1)
public class PanierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private ModuleDao moduleDao;

    @Inject
    private InscriptionService service;

    @Override
    public void init() throws ServletException {
        log(">>> PanierServlet.init()");
    }

    @Override
    public void destroy() {
        log(">>> PanierServlet.destroy()");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("cne") == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);   // TP 4 : réservé aux étudiants (contrainte de web.xml)
            return;
        }

        List<String> panier = panier(session);
        List<Module> modules = new ArrayList<>();
        for (String code : new ArrayList<>(panier)) {
            Module m = moduleDao.findByCode(code);
            if (m != null) {
                modules.add(m);
            } else {
                panier.remove(code);
            }
        }

        req.setAttribute("titre", "Mon panier");
        req.setAttribute("modules", modules);
        req.getRequestDispatcher("/WEB-INF/vues/panier.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        if (cne == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);   // TP 4 : réservé aux étudiants (contrainte de web.xml)
            return;
        }
        List<String> panier = panier(session);

        String action = req.getParameter("action");
        String code = req.getParameter("code");

        if ("ajouter".equals(action) && code != null && moduleDao.findByCode(code) != null) {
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
                    service.inscrire(cne, c);       // une transaction par module
                    validees++;
                } catch (InscriptionException e) {
                    refus.add(e.getMessage());      // R1 à R3 : un refus n'arrête pas les autres
                } catch (EJBException e) {
                    // Verrouillage optimiste : une autre inscription a modifié le module entre-temps
                    // (OptimisticLockException, enveloppée par le conteneur dans une EJBException)
                    log(">>> Validation de " + c + " par " + cne + " annulée : " + causeRacine(e));
                    refus.add(c + " vient d'être modifié par une autre inscription : réessayez");
                }
            }
            panier.clear();

            String flash = validees + " inscription(s) validée(s).";
            if (!refus.isEmpty()) {
                flash += " Refusées : " + String.join(" ; ", refus);
            }
            session.setAttribute("flash", flash);
            resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
            return;
        }

        resp.sendRedirect(req.getContextPath() + "/etudiant/panier");
    }

    /** La première exception de la chaîne (OptimisticLockException derrière l'EJBException). */
    private static String causeRacine(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
            if (t instanceof jakarta.persistence.OptimisticLockException) {
                break;
            }
        }
        return t.getClass().getName();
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
