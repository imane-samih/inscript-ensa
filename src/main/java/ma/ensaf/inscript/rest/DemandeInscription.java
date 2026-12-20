package ma.ensaf.inscript.rest;

/** Le corps de POST /api/inscriptions : {"cne": "D130000101", "code": "M231"}. */
public record DemandeInscription(String cne, String code) {
}
