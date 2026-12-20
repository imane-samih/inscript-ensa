package ma.ensaf.inscript.model;

/** Un étudiant. Mot de passe en clair : acceptable pour le TP 1 seulement (voir le TP 4). */
public class Etudiant {

    private String cne;
    private String nom;
    private String prenom;
    private String filiere;
    private String motDePasse;

    public Etudiant() {
    }

    public Etudiant(String cne, String nom, String prenom, String filiere, String motDePasse) {
        this.cne = cne;
        this.nom = nom;
        this.prenom = prenom;
        this.filiere = filiere;
        this.motDePasse = motDePasse;
    }

    public String getCne() {
        return cne;
    }

    public void setCne(String cne) {
        this.cne = cne;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
