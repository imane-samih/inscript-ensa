# Inscript'ENSA

Plateforme d'inscription aux modules de l'ENSA Fès. Projet du module **M231 · Technologie Jakarta EE et
frameworks avancés**, année universitaire 2026-2027.

**Membres :** Samih Imane, Lakhdim Fatima Zahra, Faiz Mohammed

**Version rendue :** v2 (étiquette `tp2`)

| Version | TP | Contenu | État |
|---|---|---|---|
| v1 | TP 1 | Servlets, filtres, listeners, données en mémoire | ✅ terminée ([compte rendu](reponses/tp1.md)) |
| v2 | TP 2 | JSP, MVC, JDBC, modules dans MySQL | ✅ terminée ([compte rendu](reponses/tp2.md)) |

## Lancer la version

**Prérequis :** JDK 21 ou plus, Eclipse IDE for Enterprise Java and Web Developers, Apache Tomcat 11, XAMPP
(MySQL).

1. **Base de données :** dans XAMPP, démarrer MySQL (et Apache pour phpMyAdmin). Dans phpMyAdmin
   (http://localhost/phpmyadmin), onglet SQL, exécuter [`sql/inscript_ensa.sql`](sql/inscript_ensa.sql).
   Le script crée la base `inscript_ensa`, la table `module` avec les six modules de départ, et l'utilisateur
   `inscript` / `inscript2026`. En ligne de commande :
   ```
   C:\xampp\mysql\bin\mysql.exe -u root < sql/inscript_ensa.sql
   ```
2. **Serveur :** dans Eclipse, **File → Import → Existing Projects into Workspace**, choisir ce dossier ; vérifier
   le runtime **Apache Tomcat v11.0** (Properties → Targeted Runtimes) ; puis **Run As → Run on Server**.
   Les trois bibliothèques (JSTL et pilote MySQL) sont déjà dans `src/main/webapp/WEB-INF/lib`.
   La connexion à la base se règle dans `web.xml` (`db.url`, `db.utilisateur`, `db.motDePasse`).
3. La console doit afficher :
   ```
   >>> Inscript'ENSA demarree : 6 modules dans MySQL (delaiVerificationMs = 0)
   >>> PanierServlet.init()
   ```
4. **Adresse :** http://localhost:8080/inscript/

> Les modules sont dans MySQL et survivent au redémarrage. Les étudiants et les inscriptions sont encore en
> mémoire : chaque redémarrage de Tomcat vide les inscriptions.

## Comptes de test

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `D130000101` | `salma2026` | étudiante (GI) |
| `D130000102` | `ahmed2026` | étudiant (GM), pour tester R1 |
| `D130000103` | `youssef2026` | étudiant (GI) |
| `D130000104` | `hajar2026` | étudiante (GI) |
| `admin` | `admin2026` | administrateur |

M233 est complet dès le départ (pour tester R3).

## Plan des URL

| URL (après `/inscript`) | Méthodes | Accès |
|---|---|---|
| `/modules`, `/modules/M231` | GET | tous |
| `/recherche?q=...` | GET | tous |
| `/connexion` ; `/deconnexion` | GET, POST ; POST | tous ; connecté |
| `/etudiant/dossier` | GET | étudiant |
| `/etudiant/panier` | GET, POST | étudiant |
| `/admin/inscrits`, `?code=M231` | GET | admin |
| `/admin/maintenance` | POST | admin |
| `/admin/modules/nouveau` | GET, POST | admin |
| `/admin/modules/supprimer` | POST | admin |
| `/rapport` | GET | admin |

## Ce qui fonctionne

**Version 2 (TP 2)**
- La base `inscript_ensa` et les trois bibliothèques en place ; la connexion à la base lue dans `web.xml`.
- `ModuleDao` et `ModuleDaoJdbc` : `PreparedStatement` partout, try-with-resources, `SQLException` traduite en
  `DaoException` ; le DAO créé une seule fois par `DemarrageListener` et rangé dans le contexte.
- MVC : chaque servlet fait un forward vers une vue de `WEB-INF/vues` ; aucune vue ne s'ouvre directement ;
  plus de `out.println` dans `web`.
- En-tête et pied en `.jspf` ; toute donnée affichée avec `<c:out>` ; `c:forEach`, `c:choose`, `c:url`.
- Création de module contrôlée (valeurs conservées, un message par champ) ; suppression par POST suivi d'une
  redirection, refusée pour un module qui a des inscrits.
- La dernière place protégée par `prendrePlace` (un `UPDATE` conditionnel), sans `synchronized` : la rafale
  donne 1 inscrit et 0 place.

**Version 1 (TP 1), toujours en place**
- Une servlet pour `/modules` et `/modules/*` ; 404 explicites ; recherche par forward et sendRedirect.
- Connexion avec `changeSessionId()`, déconnexion en POST, panier en session, validation en
  Post/Redirect/Get avec message flash ; règles R1, R2, R3 avec leurs messages.
- Cookie `derniereFiliere` ; compteur d'étudiants connectés (`PresenceListener`).
- Quatre filtres déclarés dans `web.xml` (Journal, Maintenance, Auth, Admin) ; `/rapport` protégé par les
  dispatchers REQUEST et FORWARD.

## Ce qui manque ou ne fonctionne pas

- Extensions facultatives du TP 2 non réalisées : modification d'un module, tables `etudiant` et `inscription`
  (les inscriptions restent en mémoire, voir Q7 du TP 2), recherche en SQL, pool de connexions JNDI.
- Extensions facultatives du TP 1 non réalisées : `/catalogue.csv`, pages d'erreur personnalisées.

## Organisation du dépôt

```
sql/inscript_ensa.sql                      script de la base (TP 2)
src/main/java/ma/ensaf/inscript/
    dao/      DaoException, ModuleDao, ModuleDaoJdbc
    model/    Module, Etudiant, Donnees, InscriptionRefusee
    web/      servlets contrôleurs, LigneInscrits, listeners
    filtre/   JournalFilter, MaintenanceFilter, AuthFilter, AdminFilter
    outils/   EssaiDao (essai du DAO), Rafale (test de concurrence)
src/main/webapp/WEB-INF/
    web.xml
    lib/      JSTL et pilote MySQL
    vues/     entete.jspf, pied.jspf et une vue JSP par page
reponses/tp1.md, reponses/tp2.md           comptes rendus
reponses/captures/tp1/, reponses/captures/tp2/
```
