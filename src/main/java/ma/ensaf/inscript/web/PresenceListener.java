package ma.ensaf.inscript.web;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionAttributeListener;
import jakarta.servlet.http.HttpSessionBindingEvent;

@WebListener
public class PresenceListener implements ServletContextListener, HttpSessionAttributeListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // Initialisation de l'attribut global "connectes" dans le ServletContext
        sce.getServletContext().setAttribute("connectes", new AtomicInteger(0));
    }

    @Override
    public void attributeAdded(HttpSessionBindingEvent event) {
        if ("cne".equals(event.getName())) {
            AtomicInteger connectes = (AtomicInteger) event.getSession().getServletContext().getAttribute("connectes");
            if (connectes != null) {
                connectes.incrementAndGet();
            }
        }
    }

    @Override
    public void attributeRemoved(HttpSessionBindingEvent event) {
        if ("cne".equals(event.getName())) {
            AtomicInteger connectes = (AtomicInteger) event.getSession().getServletContext().getAttribute("connectes");
            if (connectes != null && connectes.get() > 0) {
                connectes.decrementAndGet();
            }
        }
    }

    @Override
    public void attributeReplaced(HttpSessionBindingEvent event) {
        // Pas de changement de compteur lors d'un remplacement de valeur pour le même CNE
    }
}