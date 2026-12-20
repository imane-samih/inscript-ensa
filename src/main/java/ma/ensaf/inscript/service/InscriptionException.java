package ma.ensaf.inscript.service;

import jakarta.ejb.ApplicationException;

/**
 * Le refus d'une inscription (R1 à R4), avec son message.
 * @ApplicationException : l'exception arrive telle quelle à la servlet (le conteneur ne l'enveloppe pas
 * dans une EJBException), et rollback = true annule la transaction en cours.
 */
@ApplicationException(rollback = true)
public class InscriptionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InscriptionException(String message) {
        super(message);
    }
}
