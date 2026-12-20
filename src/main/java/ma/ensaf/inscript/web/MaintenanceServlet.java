package ma.ensaf.inscript.web;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/admin/maintenance")
public class MaintenanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) 
            throws ServletException, IOException {

        // Bascule de l'état de maintenance dans le ServletContext
        Boolean maintenance = (Boolean) getServletContext().getAttribute("maintenance");
        boolean nouvelEtat = (maintenance == null) ? true : !maintenance;
        getServletContext().setAttribute("maintenance", nouvelEtat);

        // Redirection vers le tableau de bord d'administration
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
    }
}