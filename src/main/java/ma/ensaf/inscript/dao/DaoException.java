package ma.ensaf.inscript.dao;

/**
 * Erreur d'accès aux données. Exception non vérifiée (RuntimeException) :
 * une servlet n'a pas à connaître SQLException, ni à la déclarer.
 * La cause d'origine (la SQLException) est conservée pour le diagnostic.
 */
public class DaoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
