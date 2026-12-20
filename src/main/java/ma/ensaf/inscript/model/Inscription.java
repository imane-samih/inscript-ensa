package ma.ensaf.inscript.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Une inscription : un étudiant, un module, une date. Le côté propriétaire des deux relations. */
@Entity
@Table(name = "inscription")
public class Inscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "etudiant_id")       // la clé étrangère vers etudiant
    private Etudiant etudiant;

    @ManyToOne
    @JoinColumn(name = "module_code")       // la clé étrangère vers module
    private Module module;

    @Column(name = "date_inscription")
    private LocalDate dateInscription;

    public Inscription() {
    }

    public Inscription(Etudiant etudiant, Module module, LocalDate dateInscription) {
        this.etudiant = etudiant;
        this.module = module;
        this.dateInscription = dateInscription;
    }

    public Long getId() {
        return id;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public Module getModule() {
        return module;
    }

    public LocalDate getDateInscription() {
        return dateInscription;
    }
}
