package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Fragment : ligne de contrôle, année universitaire et fin du document. Inclus par Page.fin. */
@WebServlet("/fragments/pied")
public class PiedServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ecrire(req, resp);
    }

    // E6 : même raison que dans EnteteServlet (page produite pendant un POST).
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ecrire(req, resp);
    }

    private void ecrire(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        if (req.getDispatcherType() != DispatcherType.INCLUDE) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        PrintWriter out = resp.getWriter();

        // Situation 5 : l'année vient de web.xml (context-param), pas du code.
        String annee = getServletContext().getInitParameter("anneeUniversitaire");

        // E1 / E4 : attributs posés par le conteneur pendant un forward et un include.
        Object forwardUri = req.getAttribute("jakarta.servlet.forward.request_uri");
        Object includeUri = req.getAttribute("jakarta.servlet.include.request_uri");

        out.println("<hr>");
        out.println("<footer style='font-size:0.9em; color:#333;'>");
        out.println("<p>ENSA Fès, année universitaire " + Html.echapper(annee) + "</p>");
        // Ligne de contrôle (situation 1), déplacée ici à la situation 2.
        // Tout est échappé : la query string vient de l'utilisateur.
        out.println("<p><code>" + Html.echapper(req.getMethod()) + " "
                + "requestURI = " + Html.echapper(req.getRequestURI())
                + " | servletPath = " + Html.echapper(req.getServletPath())
                + " | pathInfo = " + Html.echapper(String.valueOf(req.getPathInfo()))
                + " | queryString = " + Html.echapper(String.valueOf(req.getQueryString()))
                + "</code></p>");
        out.println("<p><code>include.request_uri = " + Html.echapper(String.valueOf(includeUri))
                + " | forward.request_uri = " + Html.echapper(String.valueOf(forwardUri))
                + "</code></p>");
        out.println("</footer>");
        out.println("</body></html>");
    }
}
