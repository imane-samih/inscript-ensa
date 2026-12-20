package ma.ensaf.inscript.dao;

import java.util.List;

import ma.ensaf.inscript.model.Module;

/**
 * Accès aux modules. Les servlets ne connaissent que cette interface : l'implémentation est passée
 * de JDBC (TP 2) à JPA (TP 3) sans toucher aux servlets.
 * prendrePlace a quitté l'interface : retirer une place fait partie d'une inscription,
 * c'est InscriptionService qui s'en charge, dans la même transaction.
 */
public interface ModuleDao {

    /** Tous les modules, triés par filière, semestre, code. */
    List<Module> findAll();

    /** Les modules d'une filière, triés par semestre, code. */
    List<Module> findByFiliere(String filiere);

    /** Le module de ce code, ou null s'il n'existe pas. */
    Module findByCode(String code);

    /** INSERT d'un nouveau module. */
    void save(Module module);

    /** DELETE du module de ce code. */
    void delete(String code);
}
