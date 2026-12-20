package ma.ensaf.inscript.dao;

import java.util.List;
import java.util.logging.Logger;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import ma.ensaf.inscript.model.Module;

/**
 * Implémentation JPA de ModuleDao. Plus une ligne de SQL : EclipseLink le génère, toujours avec des
 * paramètres (des PreparedStatement), à partir des entités et des requêtes JPQL.
 *  - @ApplicationScoped : un bean CDI, créé par le conteneur, une seule instance pour l'application ;
 *  - @Transactional : chaque méthode s'exécute dans une transaction (JTA).
 */
@ApplicationScoped
@Transactional
public class ModuleDaoJpa implements ModuleDao {

    // L'EntityManager est fourni par le serveur, relié au pool jdbc/inscript (persistence.xml)
    @PersistenceContext
    private EntityManager em;

    /** Appelée par le conteneur, une seule fois, quand il crée l'instance (à la première utilisation). */
    @PostConstruct
    void creee() {
        Logger.getLogger(ModuleDaoJpa.class.getName()).info(">>> ModuleDaoJpa créée par CDI");
    }

    @Override
    public List<Module> findAll() {
        return em.createQuery("SELECT m FROM Module m ORDER BY m.filiere, m.semestre, m.code", Module.class)
                .getResultList();
    }

    @Override
    public List<Module> findByFiliere(String filiere) {
        return em.createQuery(
                "SELECT m FROM Module m WHERE m.filiere = :filiere ORDER BY m.semestre, m.code", Module.class)
                .setParameter("filiere", filiere)
                .getResultList();
    }

    @Override
    public Module findByCode(String code) {
        return em.find(Module.class, code);           // null si le module n'existe pas
    }

    @Override
    public void save(Module module) {
        em.persist(module);                            // INSERT à la validation de la transaction
    }

    @Override
    public void delete(String code) {
        Module module = em.find(Module.class, code);
        if (module != null) {
            em.remove(module);                         // DELETE à la validation de la transaction
        }
    }
}
