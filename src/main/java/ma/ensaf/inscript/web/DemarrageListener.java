package ma.ensaf.inscript.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import ma.ensaf.inscript.model.Donnees;

/**
 * Crée les Donnees au démarrage et les range dans le ServletContext sous le nom « donnees ».
 * Q5.5 : contextInitialized est appelé AVANT l'init() des servlets loadOnStartup,
 * et contextDestroyed APRÈS leur destroy().
 */
@WebListener
public class DemarrageListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        Donnees donnees = new Donnees();

        // Situation 5 : le délai vient de web.xml (context-param), pas du code.
        String delai = ctx.getInitParameter("delaiVerificationMs");
        if (delai != null) {
            try {
                donnees.setDelaiVerificationMs(Integer.parseInt(delai.trim()));
            } catch (NumberFormatException e) {
                System.out.println(">>> delaiVerificationMs invalide : " + delai + " (0 utilisé)");
            }
        }

        ctx.setAttribute("donnees", donnees);
        System.out.println(">>> Inscript'ENSA demarree : " + donnees.modules().size()
                + " modules (delaiVerificationMs = " + delai + ")");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Donnees donnees = (Donnees) sce.getServletContext().getAttribute("donnees");
        int n = (donnees != null) ? donnees.nombreInscriptions() : 0;
        System.out.println(">>> Inscript'ENSA arretee : " + n + " inscription(s) pendant l'execution");
    }
}
