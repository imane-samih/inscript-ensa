package ma.ensaf.inscript.model;

/** Une règle métier (R1, R2, R3) n'est pas respectée. Le message est fait pour être affiché. */
public class InscriptionRefusee extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InscriptionRefusee(String message) {
        super(message);
    }
}
