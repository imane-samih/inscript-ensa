package ma.ensaf.inscript.web;

import ma.ensaf.inscript.model.Module;

/** Une ligne du tableau d'administration : un module et son nombre d'inscrits (JavaBean lu par l'EL). */
public class LigneInscrits {

    private final Module module;
    private final int inscrits;

    public LigneInscrits(Module module, int inscrits) {
        this.module = module;
        this.inscrits = inscrits;
    }

    public Module getModule() {
        return module;
    }

    public int getInscrits() {
        return inscrits;
    }
}
