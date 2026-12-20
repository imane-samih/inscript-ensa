package ma.ensaf.inscript.dao;

import java.util.List;

import ma.ensaf.inscript.model.Module;

/**
 * Accès aux modules. Les servlets ne connaissent que cette interface :
 * on peut changer d'implémentation (JDBC au TP 2, JPA au TP 3) sans toucher aux servlets.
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

    /** Retire une place s'il en reste : true si la place est prise, false si le module est complet. */
    boolean prendrePlace(String code);
}
