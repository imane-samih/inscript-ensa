package ma.ensaf.inscript.securite;

import java.io.IOException;
import java.io.PrintWriter;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Page d'erreur (web.xml, error-page) des refus prononcés par le serveur lui-même, avant toute ressource :
 * 401 (pas d'identifiants) et 403 (mauvais rôle). Pour l'API, le corps est en JSON comme toutes ses
 * erreurs ; pour les pages, un court message HTML. Le code et l'en-tête WWW-Authenticate sont conservés.
 */
@WebServlet("/erreur-acces")
public class ErreurAccesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer statut = (Integer) req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        String uri = (String) req.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        boolean nonAuthentifie = statut != null && statut == HttpServletResponse.SC_UNAUTHORIZED;
        String message = nonAuthentifie
                ? "Authentification requise"
                : "Accès refusé : votre rôle ne permet pas cette action";

        resp.setCharacterEncoding("UTF-8");
        PrintWriter out;
        if (uri != null && uri.startsWith(req.getContextPath() + "/api/")) {
            resp.setContentType("application/json");
            out = resp.getWriter();
            out.print("{\"erreur\":\"" + message + "\"}");
        } else {
            resp.setContentType("text/html");
            out = resp.getWriter();
            out.print("<!DOCTYPE html><html lang=\"fr\"><head><meta charset=\"UTF-8\"><title>" + statut
                    + " - Inscript'ENSA</title></head><body><h1>" + statut + "</h1><p>" + message
                    + "</p><p><a href=\"" + req.getContextPath() + "/modules\">Retour au catalogue</a></p>"
                    + "</body></html>");
        }
    }
}
