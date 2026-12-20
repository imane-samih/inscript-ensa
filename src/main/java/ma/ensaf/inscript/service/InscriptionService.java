package ma.ensaf.inscript.service;

import java.time.LocalDate;
import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import ma.ensaf.inscript.model.Etudiant;
import ma.ensaf.inscript.model.Inscription;
import ma.ensaf.inscript.model.Module;

/**
 * Les règles métier R1 à R4, dans un Enterprise Bean sans état.
 * Le conteneur ouvre une transaction à l'entrée de chaque méthode publique et la valide à la sortie,
 * ou l'annule si une InscriptionException (rollback = true) en sort : tout ou rien.
 */
@Stateless
public class InscriptionService {

    @PersistenceContext
    private EntityManager em;

    /** L'étudiant si le CNE et le mot de passe sont bons, sinon null. */
    public Etudiant authentifier(String cne, String motDePasse) {
        Etudiant e = etudiant(cne);
        return (e != null && e.getMotDePasse().equals(motDePasse)) ? e : null;
    }

    /** L'étudiant de ce CNE, ou null. */
    public Etudiant etudiant(String cne) {
        List<Etudiant> res = em.createQuery("SELECT e FROM Etudiant e WHERE e.cne = :cne", Etudiant.class)
                .setParameter("cne", cne)
                .getResultList();
        return res.isEmpty() ? null : res.get(0);
    }

    /** Les inscriptions d'un étudiant, triées par semestre et code. */
    public List<Inscription> inscriptionsDe(String cne) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.etudiant.cne = :cne"
                        + " ORDER BY i.module.semestre, i.module.code", Inscription.class)
                .setParameter("cne", cne)
                .getResultList();
    }

    /** Les étudiants inscrits à un module. */
    public List<Etudiant> inscritsA(String code) {
        return em.createQuery("SELECT i.etudiant FROM Inscription i WHERE i.module.code = :code"
                        + " ORDER BY i.etudiant.nom", Etudiant.class)
                .setParameter("code", code)
                .getResultList();
    }

    /** Les semestres qui ont des modules dans une filière (les boutons du dossier). */
    public List<Integer> semestresDe(String filiere) {
        return em.createQuery("SELECT DISTINCT m.semestre FROM Module m WHERE m.filiere = :filiere"
                        + " ORDER BY m.semestre", Integer.class)
                .setParameter("filiere", filiere)
                .getResultList();
    }

    /** Inscrit un étudiant à un module (R1 à R3). Un appel, une transaction. */
    public void inscrire(String cne, String code) {
        Etudiant etudiant = etudiant(cne);
        Module module = em.find(Module.class, code);
        if (etudiant == null || module == null) {
            throw new InscriptionException("Étudiant ou module inconnu");
        }
        if (dejaInscrit(etudiant, code)) {                                       // R2
            throw new InscriptionException("Déjà inscrit(e) à " + code);
        }
        ajouter(etudiant, module);
    }

    /**
     * R4 : inscrit l'étudiant à tous les modules de sa filière pour ce semestre, ou à aucun.
     * Les modules où il est déjà inscrit sont ignorés. Le premier refus annule toute la transaction.
     * Renvoie le nombre de nouvelles inscriptions.
     */
    public int inscrireAuSemestre(String cne, int semestre) {
        Etudiant etudiant = etudiant(cne);
        if (etudiant == null) {
            throw new InscriptionException("Étudiant inconnu");
        }
        List<Module> modules = em.createQuery("SELECT m FROM Module m WHERE m.filiere = :filiere"
                        + " AND m.semestre = :semestre ORDER BY m.code", Module.class)
                .setParameter("filiere", etudiant.getFiliere())
                .setParameter("semestre", semestre)
                .getResultList();

        int nouvelles = 0;
        for (Module module : modules) {
            if (dejaInscrit(etudiant, module.getCode())) {
                continue;
            }
            ajouter(etudiant, module);
            em.flush();             // envoie tout de suite INSERT et UPDATE à MySQL, sans valider
            nouvelles++;
        }
        return nouvelles;
    }

    private boolean dejaInscrit(Etudiant etudiant, String code) {
        return em.createQuery("SELECT COUNT(i) FROM Inscription i"
                        + " WHERE i.etudiant = :etudiant AND i.module.code = :code", Long.class)
                .setParameter("etudiant", etudiant)
                .setParameter("code", code)
                .getSingleResult() > 0;
    }

    /** Le cœur, partagé par inscrire et inscrireAuSemestre. */
    private void ajouter(Etudiant etudiant, Module module) {
        if (!module.getFiliere().equals(etudiant.getFiliere())) {               // R1
            throw new InscriptionException(module.getCode()
                    + " n'est pas un module de la filière " + etudiant.getFiliere());
        }
        if (module.isComplet()) {                                                 // R3
            throw new InscriptionException(module.getCode() + " est complet");
        }
        em.persist(new Inscription(etudiant, module, LocalDate.now()));
        module.setPlaces(module.getPlaces() - 1);   // entité gérée : UPDATE à la validation
    }
}
