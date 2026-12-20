package ma.ensaf.inscript.filtre;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;

        // Sans CNE en session, redirection immédiate vers la mire de connexion
        if (cne == null) {
            resp.sendRedirect(req.getContextPath() + "/connexion");
            return;
        }

        chain.doFilter(request, response);
    }
}