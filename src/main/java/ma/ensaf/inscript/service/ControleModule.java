package ma.ensaf.inscript.service;

import java.util.LinkedHashMap;
import java.util.Map;

import ma.ensaf.inscript.model.Module;

/**
 * Les cinq contrôles d'un nouveau module, partagés par le formulaire (NouveauModuleServlet) et
 * l'API REST (POST /api/modules) : les mêmes règles, les mêmes messages.
 * L'existence du code n'est pas contrôlée ici : le formulaire l'affiche sous le champ, l'API répond 409.
 */
public final class ControleModule {

    private ControleModule() {
    }

    /** Champ → message ; vide si tout est correct. Un nombre absent ou illisible est passé comme null. */
    public static Map<String, String> erreurs(String code, String intitule, String filiere,
                                             Integer semestre, Integer places) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (code == null || !code.matches("[A-Z][0-9]{3}")) {
            erreurs.put("code", "Une lettre majuscule et trois chiffres (ex. M231)");
        }
        if (intitule == null || intitule.isBlank()) {
            erreurs.put("intitule", "L'intitulé est obligatoire");
        }
        if (!Module.filiereExiste(filiere)) {
            erreurs.put("filiere", "GI ou GM");
        }
        if (semestre == null || semestre < 1 || semestre > 10) {
            erreurs.put("semestre", "Un nombre de 1 à 10");
        }
        if (places == null || places < 0) {
            erreurs.put("places", "Un nombre positif ou nul");
        }
        return erreurs;
    }
}
