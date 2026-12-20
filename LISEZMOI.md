# Inscript'ENSA

Plateforme d'inscription aux modules de l'ENSA Fès. Projet du module **M231 · Technologie Jakarta EE et
frameworks avancés**, année universitaire 2026-2027.

**Membres :** Samih Imane, Lakhdim Fatima Zahra, Faiz Mohammed

**Version rendue :** v3 (étiquette `tp3`)

| Version | TP | Contenu | État |
|---|---|---|---|
| v1 | TP 1 | Servlets, filtres, listeners, données en mémoire | ✅ terminée ([compte rendu](reponses/tp1.md)) |
| v2 | TP 2 | JSP, MVC, JDBC, modules dans MySQL | ✅ terminée ([compte rendu](reponses/tp2.md)) |
| v3 | TP 3 | Maven, JPA, CDI, Enterprise Beans et transactions sur GlassFish | ✅ terminée ([compte rendu](reponses/tp3.md)) |

## Lancer la version

**Prérequis :** JDK 21, Eclipse IDE for Enterprise Java and Web Developers (avec Maven intégré), Eclipse
GlassFish 8 dans `C:\glassfish8`, XAMPP (MySQL), le pilote `mysql-connector-j`.

1. **Base de données :** dans XAMPP, démarrer MySQL (et Apache pour phpMyAdmin). Dans phpMyAdmin
   (http://localhost/phpmyadmin), onglet SQL, en root, exécuter
   [`sql/inscript_ensa_s4.sql`](sql/inscript_ensa_s4.sql) puis [`sql/mots_de_passe_tp3.sql`](sql/mots_de_passe_tp3.sql).
   Les scripts créent les tables `module`, `etudiant` et `inscription`, les données de départ, les mots de passe
   et l'utilisateur `inscript` / `inscript2026`. En ligne de commande :
   ```
   C:\xampp\mysql\bin\mysql.exe -u root < sql/inscript_ensa_s4.sql
   C:\xampp\mysql\bin\mysql.exe -u root < sql/mots_de_passe_tp3.sql
   ```
2. **Serveur (une seule fois) :** arrêter Tomcat (port 8080), puis dans une invite de commandes :
   ```
   cd C:\glassfish8\bin
   asadmin start-domain --verbose
   ```
   Dans une seconde invite, déclarer la base dans le serveur :
   ```
   asadmin add-library chemin\vers\mysql-connector-j.jar
   asadmin restart-domain
   asadmin create-jdbc-connection-pool --restype javax.sql.DataSource --datasourceclassname com.mysql.cj.jdbc.MysqlDataSource --property user=inscript:password=inscript2026:serverName=localhost:databaseName=inscript_ensa InscriptPool
   asadmin ping-connection-pool InscriptPool
   asadmin create-jdbc-resource --connectionpoolid InscriptPool jdbc/inscript
   ```
3. **Construire et déployer :** dans Eclipse, **File → Import → Maven → Existing Maven Projects**, choisir ce
   dossier ; puis **Run As → Maven build…**, Goals `package`, Profiles `glassfish` (ou `mvn package -Pglassfish`).
   Le WAR est écrit dans `C:\glassfish8\glassfish\domains\domain1\autodeploy` et GlassFish le déploie seul.
4. Le journal de GlassFish doit afficher :
   ```
   >>> ModuleDaoJpa créée par CDI
   >>> Inscript'ENSA demarree : 6 modules dans MySQL (JPA)
   inscript was successfully deployed in ... milliseconds.
   ```
5. **Adresse :** http://localhost:8080/inscript/ (console d'administration de GlassFish : http://localhost:4848)

> Toutes les données (modules, étudiants, inscriptions) sont dans MySQL et survivent au redémarrage. Seul le
> panier est en session.

## Comptes de test

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `D130000101` | `salma2026` | étudiante (GI) |
| `D130000102` | `ahmed2026` | étudiant (GM), pour tester R1 |
| `D130000103` | `youssef2026` | étudiant (GI), inscrit en M231 et M232 au départ |
| `D130000104` | `hajar2026` | étudiante (GI), inscrite en M233 au départ |
| `admin` | `admin2026` | administrateur (mot de passe lu dans `web.xml`, `admin.motDePasse`) |

M233 est complet dès le départ (pour tester R3 et R4).

## Plan des URL

| URL (après `/inscript`) | Méthodes | Accès |
|---|---|---|
| `/modules`, `/modules/M231` | GET | tous |
| `/recherche?q=...` | GET | tous |
| `/connexion` ; `/deconnexion` | GET, POST ; POST | tous ; connecté |
| `/etudiant/dossier` | GET | étudiant |
| `/etudiant/panier` | GET, POST | étudiant |
| `/etudiant/semestre` | POST | étudiant |
| `/admin/inscrits`, `?code=M231` | GET | admin |
| `/admin/maintenance` | POST | admin |
| `/admin/modules/nouveau` | GET, POST | admin |
| `/admin/modules/supprimer` | POST | admin |
| `/rapport` | GET | admin |

## Ce qui fonctionne

**Version 3 (TP 3)**
- Projet Maven, une seule dépendance (`jakarta.jakartaee-api` 11.0.0, `provided`) ; `WEB-INF/lib` vide ;
  `inscript.war` déployé sur GlassFish par le profil `glassfish` (dossier `autodeploy`).
- La base déclarée dans le serveur (pool `InscriptPool`, ressource `jdbc/inscript`) ; `persistence.xml` sur
  `jdbc/inscript`, avec le SQL envoyé par JPA affiché dans le journal.
- Les entités `Module` (avec `@Version`), `Etudiant` et `Inscription`, reliées par `@ManyToOne` et
  `@OneToMany(mappedBy = ...)`.
- `ModuleDaoJpa` (`@ApplicationScoped`, `@Transactional`) derrière l'interface `ModuleDao` ; `@Inject` dans toutes
  les servlets et dans `DemarrageListener`.
- `InscriptionService` (`@Stateless`) : authentification, dossier, inscrits, `inscrire` (R1 à R3) et
  `inscrireAuSemestre` (R4, tout ou rien) ; `InscriptionException` avec `@ApplicationException(rollback = true)`.
- Bouton « S'inscrire à tout le semestre N » dans le dossier ; message flash du résultat ou du refus.
- La dernière place protégée par le verrouillage optimiste : la rafale donne 1 inscrit, 0 place et des refus
  clairs (« M299 vient d'être modifié par une autre inscription : réessayez »), sans réponse 500.

**Versions 1 et 2, toujours en place**
- MVC : servlets contrôleurs et vues JSP dans `WEB-INF/vues` ; `<c:out>` partout ; création et suppression de
  modules contrôlées.
- Une servlet pour `/modules` et `/modules/*` ; 404 explicites ; recherche par forward et sendRedirect.
- Connexion avec `changeSessionId()`, déconnexion en POST, panier en session, validation en Post/Redirect/Get
  avec message flash ; cookie `derniereFiliere` ; compteur d'étudiants connectés.
- Quatre filtres déclarés dans `web.xml` (Journal, Maintenance, Auth, Admin) ; `/rapport` protégé par les
  dispatchers REQUEST et FORWARD.

## Ce qui manque ou ne fonctionne pas

- Extensions facultatives du TP 3 non réalisées : intercepteur `@Journalise`, page des inscrits en une requête
  (`JOIN FETCH`), désinscription, `@Singleton @Startup`.
- Les mots de passe des étudiants sont en clair dans la base, et le compte admin est vérifié par la servlet : la
  sécurité sera confiée au serveur au TP 4.
- Extensions facultatives des TP 1 et 2 non réalisées : `/catalogue.csv`, pages d'erreur personnalisées,
  modification d'un module.

## Organisation du dépôt

```
pom.xml                                    projet Maven (une dépendance, profil glassfish)
sql/inscript_ensa_s4.sql                   la base du TP 3 (module, etudiant, inscription)
sql/mots_de_passe_tp3.sql                  les mots de passe des étudiants
sql/inscript_ensa.sql                      la base du TP 2 (historique)
src/main/java/ma/ensaf/inscript/
    model/    entités Module, Etudiant, Inscription
    dao/      ModuleDao, ModuleDaoJpa
    service/  InscriptionService, InscriptionException
    web/      servlets contrôleurs, LigneInscrits, listeners
    filtre/   JournalFilter, MaintenanceFilter, AuthFilter, AdminFilter
    outils/   Rafale (test de concurrence)
src/main/resources/META-INF/persistence.xml
src/main/webapp/WEB-INF/
    web.xml, beans.xml
    vues/     entete.jspf, pied.jspf et une vue JSP par page
reponses/tp1.md, reponses/tp2.md, reponses/tp3.md     comptes rendus
reponses/captures/tp1/, tp2/, tp3/
```
