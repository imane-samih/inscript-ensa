package ma.ensaf.inscript.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import ma.ensaf.inscript.dao.ModuleDao;

/**
 * TP 2 : les modules vivent dans MySQL, derrière le ModuleDao.
 * Les étudiants et les inscriptions restent en mémoire (leurs tables sont une extension).
 */
public class Donnees {

    private final ModuleDao moduleDao;
    private final Map<String, Etudiant> etudiants = new LinkedHashMap<>();
    // Inscriptions en mémoire : CNE -> modules. Plus de synchronized dans inscrire(),
    // donc des collections sûres quand plusieurs threads écrivent en même temps.
    private final Map<String, List<Module>> inscriptions = new ConcurrentHashMap<>();
    private int delaiVerificationMs = 0;

    public Donnees(ModuleDao moduleDao) {
        this.moduleDao = moduleDao;

        // Les étudiants de départ (TP 1), toujours en mémoire
        etudiants.put("D130000101", new Etudiant("D130000101", "Alaoui", "Salma", "GI", "salma2026"));
        etudiants.put("D130000102", new Etudiant("D130000102", "Bennani", "Ahmed", "GM", "ahmed2026"));
        etudiants.put("D130000103", new Etudiant("D130000103", "El Idrissi", "Youssef", "GI", "youssef2026"));
        etudiants.put("D130000104", new Etudiant("D130000104", "Tazi", "Hajar", "GI", "hajar2026"));
    }

    public void setDelaiVerificationMs(int delaiVerificationMs) {
        this.delaiVerificationMs = delaiVerificationMs;
    }

    // ----- Modules : délégués au DAO -----

    public List<Module> modules() {
        return moduleDao.findAll();
    }

    public List<Module> modulesDe(String filiere) {
        return moduleDao.findByFiliere(filiere);
    }

    public Module module(String code) {
        return moduleDao.findByCode(code);
    }

    public void ajouterModule(Module m) {
        moduleDao.save(m);
    }

    public boolean filiereExiste(String filiere) {
        return "GI".equals(filiere) || "GM".equals(filiere);
    }

    // ----- Étudiants et inscriptions : en mémoire -----

    public Etudiant etudiant(String cne) {
        return etudiants.get(cne);
    }

    public boolean connecter(String cne, String mdp) {
        Etudiant e = etudiants.get(cne);
        return e != null && e.getMotDePasse().equals(mdp);
    }

    public boolean estAdmin(String id, String mdp) {
        return "admin".equals(id) && "admin2026".equals(mdp);
    }

    public List<Module> inscriptionsDe(String cne) {
        List<Module> list = inscriptions.get(cne);
        return (list != null) ? new ArrayList<>(list) : Collections.emptyList();
    }

    public List<Etudiant> inscritsA(String code) {
        List<Etudiant> res = new ArrayList<>();
        for (Map.Entry<String, List<Module>> entry : inscriptions.entrySet()) {
            for (Module m : entry.getValue()) {
                if (m.getCode().equals(code)) {
                    res.add(etudiants.get(entry.getKey()));
                    break;
                }
            }
        }
        return res;
    }

    /** Nombre total d'inscriptions faites depuis le démarrage (affiché par DemarrageListener à l'arrêt). */
    public int nombreInscriptions() {
        int total = 0;
        for (List<Module> liste : inscriptions.values()) {
            total += liste.size();
        }
        return total;
    }

    /**
     * Inscrit un étudiant à un module. Plus de synchronized : la dernière place est protégée
     * par la base elle-même, dans ModuleDao.prendrePlace (un seul UPDATE conditionnel).
     */
    public void inscrire(String cne, String code) throws InscriptionRefusee {
        Etudiant e = etudiants.get(cne);
        Module m = moduleDao.findByCode(code);
        if (e == null || m == null) {
            throw new InscriptionRefusee("Étudiant ou module inconnu");
        }

        // R1 : un étudiant ne s'inscrit qu'aux modules de sa filière
        if (!m.getFiliere().equals(e.getFiliere())) {
            throw new InscriptionRefusee(m.getCode() + " n'est pas un module de la filière " + e.getFiliere());
        }

        // R2 : jamais deux fois au même module
        List<Module> mesInscriptions = inscriptions.computeIfAbsent(cne, k -> new CopyOnWriteArrayList<>());
        for (Module ins : mesInscriptions) {
            if (ins.getCode().equals(code)) {
                throw new InscriptionRefusee("Déjà inscrit(e) à " + m.getCode());
            }
        }

        // Délai simulé (web.xml), le même qu'au TP 1
        if (delaiVerificationMs > 0) {
            try {
                Thread.sleep(delaiVerificationMs);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        // R3, vérifiée par la base : la place se prend dans un seul UPDATE atomique
        if (!moduleDao.prendrePlace(code)) {
            throw new InscriptionRefusee(code + " est complet");
        }
        mesInscriptions.add(m);
    }
}
