package ma.ensaf.inscript.model;

import java.util.List;

public interface ModuleDao {
    List<Module> tous() throws DaoException;
    List<Module> parFiliere(String filiere) throws DaoException;
    Module parCode(String code) throws DaoException;
    void ajouter(Module module) throws DaoException;
    void supprimer(String code) throws DaoException;
}
