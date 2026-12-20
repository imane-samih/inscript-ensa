package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.InscriptionRefusee;
import ma.ensaf.inscript.model.Module;

/**
 * Le panier (List<String> de codes) rangé dans la session. loadOnStartup = 1.
 * Une seule instance pour tous les threads : aucun attribut d'instance lié à une requête.
 */
@WebServlet(urlPatterns = "/etudiant/panier", loadOnStartup = 1)
public class PanierServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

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
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");

        // Les modules du panier, lus dans la base (un code dont le module a été supprimé est retiré)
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
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }
        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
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
                    donnees.inscrire(cne, c);       // R1, R2 dans Donnees ; R3 par la base (prendrePlace)
                    validees++;
                } catch (InscriptionRefusee e) {
                    refus.add(e.getMessage());      // un refus n'arrête pas les autres
                }
            }
            panier.clear();

            String flash = validees + " inscription(s) validée(s).";
            if (!refus.isEmpty()) {
                flash += " Refusées : " + String.join(" ; ", refus);
            }
            session.setAttribute("flash", flash);

            // Post/Redirect/Get
            resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
            return;
        }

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
