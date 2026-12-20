package ma.ensaf.inscript.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.service.InscriptionService;

/** Page d'administration, protégée par AdminFilter (R5). Passe par le DAO et le service. */
@WebServlet("/admin/inscrits")
public class InscritsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Inject
    private ModuleDao moduleDao;

    @Inject
    private InscriptionService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String code = req.getParameter("code");

        if (code != null && !code.isBlank()) {
            code = code.trim();
            Module m = moduleDao.findByCode(code);
            if (m == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
                return;
            }
            req.setAttribute("titre", "Inscrits à " + m.getCode() + " - " + m.getIntitule());
            req.setAttribute("module", m);
            req.setAttribute("inscrits", service.inscritsA(code));
            req.getRequestDispatcher("/WEB-INF/vues/inscrits.jsp").forward(req, resp);
            return;
        }

        List<LigneInscrits> lignes = new ArrayList<>();
        for (Module m : moduleDao.findAll()) {
            lignes.add(new LigneInscrits(m, service.inscritsA(m.getCode()).size()));
        }

        HttpSession session = req.getSession(false);
        if (session != null) {
            req.setAttribute("flash", session.getAttribute("flash"));
            session.removeAttribute("flash");
        }

        req.setAttribute("titre", "Administration : inscrits par module");
        req.setAttribute("lignes", lignes);
        req.setAttribute("maintenance", Boolean.TRUE.equals(getServletContext().getAttribute("maintenance")));
        req.getRequestDispatcher("/WEB-INF/vues/inscrits.jsp").forward(req, resp);
    }
}
