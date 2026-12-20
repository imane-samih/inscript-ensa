package ma.ensaf.inscript.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Un module d'enseignement : une entité JPA, une ligne de la table module. */
@Entity
@Table(name = "module")
public class Module {

    @Id
    @Column(length = 10)
    private String code;            // une lettre majuscule et trois chiffres : M231

    @Column(nullable = false, length = 100)
    private String intitule;

    @Column(nullable = false, length = 10)
    private String filiere;         // GI ou GM

    private int semestre;           // de 1 à 10
    private int places;             // places restantes

    // Verrouillage optimiste : JPA ajoute « AND version = ? » à chaque UPDATE et incrémente la version
    @Version
    private int version;

    // Le côté inverse de la relation : la clé étrangère est dans inscription (Inscription.module)
    @OneToMany(mappedBy = "module")
    private List<Inscription> inscriptions = new ArrayList<>();

    public Module() {
    }

    public Module(String code, String intitule, String filiere, int semestre, int places) {
        this.code = code;
        this.intitule = intitule;
        this.filiere = filiere;
        this.semestre = semestre;
        this.places = places;
    }

    /** Un calcul, pas une colonne : JPA lit les attributs (l'@Id est sur un attribut), pas les méthodes. */
    public boolean isComplet() {
        return places <= 0;
    }

    /** Les deux filières de l'école. */
    public static boolean filiereExiste(String filiere) {
        return "GI".equals(filiere) || "GM".equals(filiere);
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

    public int getVersion() {
        return version;
    }

    public List<Inscription> getInscriptions() {
        return inscriptions;
    }
}
