package ma.ensaf.inscript.filtre;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Situation 4 : trace chaque requête avant et après la servlet. Déclaré dans web.xml (1er). */
public class JournalFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        long debut = System.currentTimeMillis();
        String uri = req.getRequestURI();

        System.out.println("--> " + req.getMethod() + " " + uri);  // AVANT la servlet

        chain.doFilter(request, response);                          // la suite de la chaîne

        long duree = System.currentTimeMillis() - debut;            // APRÈS la servlet
        System.out.println("<-- " + resp.getStatus() + " " + uri + " en " + duree + " ms");
    }
}
