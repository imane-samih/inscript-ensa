package ma.ensaf.inscript.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Donnees {

    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Map<String, Etudiant> etudiants = new LinkedHashMap<>();
    // Inscriptions représentées sous forme de Map <CNE_étudiant, List<Module>>
    private final Map<String, List<Module>> inscriptions = new LinkedHashMap<>();
    private int delaiVerificationMs = 0;

    public Donnees() {
        // Initialisation des modules de départ (TP 1)
        ajouterModule(new Module("M231", "Technologie Jakarta EE et frameworks avancés", "GI", 3, 40));
        ajouterModule(new Module("M232", "Bases de données avancées et NoSQL", "GI", 3, 35));
        ajouterModule(new Module("M233", "Réseaux et sécurité", "GI", 3, 0)); // complet
        ajouterModule(new Module("M241", "Intelligence artificielle", "GI", 4, 30));
        ajouterModule(new Module("M311", "Mécanique des fluides", "GM", 3, 25));
        ajouterModule(new Module("M312", "Conception assistée par ordinateur", "GM", 3, 20));

        // Initialisation des étudiants de départ (TP 1)
        etudiants.put("D130000101", new Etudiant("D130000101", "Alaoui", "Salma", "GI", "salma2026"));
        etudiants.put("D130000102", new Etudiant("D130000102", "Bennani", "Ahmed", "GM", "ahmed2026"));
        etudiants.put("D130000103", new Etudiant("D130000103", "El Idrissi", "Youssef", "GI", "youssef2026"));
        etudiants.put("D130000104", new Etudiant("D130000104", "Tazi", "Hajar", "GI", "hajar2026"));
    }

    public void setDelaiVerificationMs(int delaiVerificationMs) {
        this.delaiVerificationMs = delaiVerificationMs;
    }

    public List<Module> modules() {
        return new ArrayList<>(modules.values());
    }

    public boolean filiereExiste(String filiere) {
        return "GI".equals(filiere) || "GM".equals(filiere);
    }

    public List<Module> modulesDe(String filiere) {
        List<Module> res = new ArrayList<>();
        for (Module m : modules.values()) {
            if (m.getFiliere().equalsIgnoreCase(filiere)) {
                res.add(m);
            }
        }
        return res;
    }

    public Module module(String code) {
        return modules.get(code);
    }

    public void ajouterModule(Module m) {
        modules.put(m.getCode(), m);
    }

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
    public synchronized int nombreInscriptions() {
        int total = 0;
        for (List<Module> liste : inscriptions.values()) {
            total += liste.size();
        }
        return total;
    }

    // Situation 5 : synchronized rend atomiques « vérifier qu'il reste une place » (R3)
    // et « retirer la place » : un seul thread à la fois exécute inscrire().
    public synchronized void inscrire(String cne, String codeModule) throws InscriptionRefusee {
        Etudiant e = etudiants.get(cne);
        Module m = modules.get(codeModule);

        if (e == null || m == null) {
            throw new InscriptionRefusee("Étudiant ou module inconnu");
        }

        // Règle R1 : Vérification de la filière
        if (!m.getFiliere().equals(e.getFiliere())) {
            throw new InscriptionRefusee(m.getCode() + " n'est pas un module de la filière " + e.getFiliere());
        }

        // Règle R2 : Anti-doublon
        List<Module> mesInscriptions = inscriptions.computeIfAbsent(cne, k -> new ArrayList<>());
        for (Module ins : mesInscriptions) {
            if (ins.getCode().equals(codeModule)) {
                throw new InscriptionRefusee("Déjà inscrit(e) à " + m.getCode());
            }
        }

        // Règle R3 : Vérification des places disponibles (« il reste une place »)
        if (m.isComplet()) {
            throw new InscriptionRefusee(m.getCode() + " est complet");
        }

        // Situation 5 : délai simulé ENTRE « il reste une place » et « je la retire »
        // (le temps d'une vérification en base). Sans synchronized, d'autres threads
        // peuvent passer le test R3 pendant cette pause : c'est la course.
        if (delaiVerificationMs > 0) {
            try {
                Thread.sleep(delaiVerificationMs);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        // « je la retire »
        mesInscriptions.add(m);
        m.setPlaces(m.getPlaces() - 1);
    }
}
