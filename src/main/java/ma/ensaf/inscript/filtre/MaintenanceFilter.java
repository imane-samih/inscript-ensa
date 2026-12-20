package ma.ensaf.inscript.filtre;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class MaintenanceFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        Boolean maintenance = (Boolean) req.getServletContext().getAttribute("maintenance");

        if (Boolean.TRUE.equals(maintenance)) {
            String chemin = req.getRequestURI().substring(req.getContextPath().length());

            // On laisse passer uniquement l'administration et la connexion.
            // (Les vues de WEB-INF/vues sont atteintes par forward : ce filtre, en REQUEST, ne les voit pas.)
            boolean autorise = chemin.startsWith("/admin/")
                    || chemin.equals("/connexion");

            if (!autorise) {
                resp.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Inscript'ENSA est en maintenance");
                return;
            }
        }

        chain.doFilter(request, response);
    }
}