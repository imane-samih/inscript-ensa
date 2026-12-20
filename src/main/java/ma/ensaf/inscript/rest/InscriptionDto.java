package ma.ensaf.inscript.rest;

import java.time.LocalDate;

import ma.ensaf.inscript.model.Inscription;

/** Une inscription d'un étudiant, vue par l'API. */
public record InscriptionDto(String code, String intitule, int semestre, LocalDate date) {

    public static InscriptionDto de(Inscription i) {
        return new InscriptionDto(i.getModule().getCode(), i.getModule().getIntitule(),
                i.getModule().getSemestre(), i.getDateInscription());
    }
}
