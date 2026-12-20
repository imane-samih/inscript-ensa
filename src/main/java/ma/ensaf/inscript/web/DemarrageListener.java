package ma.ensaf.inscript.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import ma.ensaf.inscript.dao.DaoException;
import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.dao.ModuleDaoJdbc;
import ma.ensaf.inscript.model.Donnees;

/**
 * Au démarrage : lit la connexion à la base dans web.xml, crée UN SEUL ModuleDaoJdbc pour toute
 * l'application (rangé dans le contexte sous le nom « moduleDao »), puis les Donnees.
 * contextInitialized est appelé AVANT l'init() des servlets loadOnStartup,
 * et contextDestroyed APRÈS leur destroy().
 */
@WebListener
public class DemarrageListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();

        // Sous Tomcat, le gestionnaire de pilotes est initialisé avant le chargement des .jar
        // de WEB-INF/lib : il faut lui désigner le pilote, une fois, au démarrage.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Pilote JDBC introuvable dans WEB-INF/lib", e);
        }

        // La connexion vient de web.xml, pas du code
        ModuleDao moduleDao = new ModuleDaoJdbc(
                ctx.getInitParameter("db.url"),
                ctx.getInitParameter("db.utilisateur"),
                ctx.getInitParameter("db.motDePasse"));
        ctx.setAttribute("moduleDao", moduleDao);

        Donnees donnees = new Donnees(moduleDao);
        String delai = ctx.getInitParameter("delaiVerificationMs");
        if (delai != null) {
            try {
                donnees.setDelaiVerificationMs(Integer.parseInt(delai.trim()));
            } catch (NumberFormatException e) {
                ctx.log(">>> delaiVerificationMs invalide : " + delai + " (0 utilisé)");
            }
        }
        ctx.setAttribute("donnees", donnees);

        try {
            ctx.log(">>> Inscript'ENSA demarree : " + moduleDao.findAll().size()
                    + " modules dans MySQL (delaiVerificationMs = " + delai + ")");
        } catch (DaoException e) {
            ctx.log(">>> Inscript'ENSA demarree, mais la base ne repond pas : "
                    + e.getMessage() + " (" + e.getCause() + ")");
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Donnees donnees = (Donnees) sce.getServletContext().getAttribute("donnees");
        int n = (donnees != null) ? donnees.nombreInscriptions() : 0;
        sce.getServletContext().log(">>> Inscript'ENSA arretee : " + n + " inscription(s) pendant l'execution");
    }
}
