package ma.ensaf.inscript.rest;

import ma.ensaf.inscript.model.Module;

/** Un module tel que l'API le montre (et le reçoit en POST) : jamais l'entité elle-même. */
public record ModuleDto(String code, String intitule, String filiere, int semestre, int places, boolean complet) {

    public static ModuleDto de(Module m) {
        return new ModuleDto(m.getCode(), m.getIntitule(), m.getFiliere(), m.getSemestre(), m.getPlaces(),
                m.isComplet());
    }
}
