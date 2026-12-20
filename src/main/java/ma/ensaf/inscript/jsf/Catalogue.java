package ma.ensaf.inscript.jsf;

import java.io.Serializable;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.security.enterprise.SecurityContext;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Etudiant;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.service.InscriptionException;
import ma.ensaf.inscript.service.InscriptionService;

/**
 * Le bean de la page /etudiant/catalogue.xhtml. @ViewScoped : il vit tant que l'étudiant reste sur la page
 * (requêtes AJAX et clics sur « S'inscrire » compris) ; il garde donc le semestre choisi. Il doit être
 * Serializable, car le serveur peut le ranger avec la session.
 */
@Named
@ViewScoped
public class Catalogue implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private SecurityContext securite;

    @Inject
    private InscriptionService service;

    @Inject
    private ModuleDao moduleDao;

    private String cne;
    private String filiere;
    private List<Integer> semestres;
    private int semestre;

    @PostConstruct
    void init() {
        // Jakarta Security : l'appelant authentifié ; son nom est le CNE
        cne = securite.getCallerPrincipal().getName();
        Etudiant etudiant = service.etudiant(cne);
        filiere = etudiant.getFiliere();
        semestres = service.semestresDe(filiere);
        semestre = semestres.isEmpty() ? 0 : semestres.get(0);
    }

    /** Les modules de la filière de l'étudiant pour le semestre choisi. */
    public List<Module> getModules() {
        return moduleDao.findByFiliere(filiere).stream()
                .filter(m -> m.getSemestre() == semestre)
                .toList();
    }

    /** « S'inscrire » sur une ligne : appelle le service et affiche le résultat dans h:messages. */
    public void inscrire(String code) {
        FacesContext faces = FacesContext.getCurrentInstance();
        try {
            service.inscrire(cne, code);
            faces.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                    "Inscription enregistrée : " + code, null));
        } catch (InscriptionException e) {
            faces.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Inscription refusée : " + e.getMessage(), null));
        }
    }

    public String getCne() {
        return cne;
    }

    public String getFiliere() {
        return filiere;
    }

    public List<Integer> getSemestres() {
        return semestres;
    }

    public int getSemestre() {
        return semestre;
    }

    public void setSemestre(int semestre) {
        this.semestre = semestre;
    }
}
