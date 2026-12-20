package ma.ensaf.inscript.web;

import jakarta.inject.Inject;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import ma.ensaf.inscript.dao.ModuleDao;

/**
 * TP 3 : le listener n'assemble plus rien. Le DAO et le service sont créés et injectés par le conteneur
 * (CDI, EJB) ; Donnees a disparu. Il ne reste que les messages de démarrage et d'arrêt.
 */
@WebListener
public class DemarrageListener implements ServletContextListener {

    @Inject
    private ModuleDao moduleDao;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().log(">>> Inscript'ENSA demarree : "
                + moduleDao.findAll().size() + " modules dans MySQL (JPA)");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        sce.getServletContext().log(">>> Inscript'ENSA arretee");
    }
}
