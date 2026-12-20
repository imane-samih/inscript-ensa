package ma.ensaf.inscript.securite;

import java.io.IOException;
import java.util.ArrayList;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Sur /etudiant/* : le serveur a déjà authentifié l'étudiant (contrainte de web.xml). Ce filtre recopie
 * son identifiant (request.getRemoteUser(), le CNE) dans l'attribut de session « cne », s'il n'y est pas
 * encore : les pages des versions précédentes et le compteur de connectés continuent de fonctionner.
 */
public class IdentiteFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        String cne = req.getRemoteUser();

        if (cne != null && req.isUserInRole("etudiant")) {
            HttpSession session = req.getSession();
            if (!cne.equals(session.getAttribute("cne"))) {
                if (session.getAttribute("panier") == null) {
                    session.setAttribute("panier", new ArrayList<String>());
                }
                session.setAttribute("cne", cne);           // PresenceListener : +1
            }
        }
        chain.doFilter(request, response);
    }
}
