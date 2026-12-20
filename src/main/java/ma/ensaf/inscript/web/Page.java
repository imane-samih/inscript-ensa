package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Situation 2 : chaque page s'écrit en trois temps.
 * <pre>
 * PrintWriter out = Page.debut(request, response, "Catalogue des modules");
 * // ... le contenu de la page ...
 * Page.fin(request, response);
 * </pre>
 * L'en-tête et le pied sont écrits une seule fois, dans EnteteServlet et PiedServlet,
 * et insérés par include.
 */
public final class Page {

    private Page() {
    }

    public static PrintWriter debut(HttpServletRequest request, HttpServletResponse response, String titre)
            throws ServletException, IOException {
        // Le type et l'encodage sont fixés ICI, par la page appelante : pendant un include,
        // le fragment inclus ne peut plus modifier les en-têtes de la réponse (Q2.2).
        response.setContentType("text/html;charset=UTF-8");
        // Le titre passe à l'en-tête par un attribut de REQUÊTE : include partage la même requête.
        request.setAttribute("titre", titre);
        PrintWriter out = response.getWriter();
        request.getRequestDispatcher("/fragments/entete").include(request, response);
        return out;
    }

    public static void fin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/fragments/pied").include(request, response);
    }
}
