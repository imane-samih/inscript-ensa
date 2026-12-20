package ma.ensaf.inscript.model;

/** Un module d'enseignement : un JavaBean (constructeur vide, getters et setters). */
public class Module {

    private String code;        // une lettre majuscule et trois chiffres : M231
    private String intitule;
    private String filiere;     // GI ou GM
    private int semestre;       // de 1 à 10
    private int places;         // places restantes

    public Module() {
    }

    public Module(String code, String intitule, String filiere, int semestre, int places) {
        this.code = code;
        this.intitule = intitule;
        this.filiere = filiere;
        this.semestre = semestre;
        this.places = places;
    }

    public boolean isComplet() {
        return places <= 0;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getIntitule() {
        return intitule;
    }

    public void setIntitule(String intitule) {
        this.intitule = intitule;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public int getSemestre() {
        return semestre;
    }

    public void setSemestre(int semestre) {
        this.semestre = semestre;
    }

    public int getPlaces() {
        return places;
    }

    public void setPlaces(int places) {
        this.places = places;
    }
}
