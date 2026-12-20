# Inscript'ENSA

Plateforme d'inscription aux modules de l'ENSA Fès. Projet du module **M231 · Technologie Jakarta EE et
frameworks avancés**, année universitaire 2026-2027.

**Membres :** Samih Imane, Lakhdim Fatima Zahra, Faiz Mohammed

**Version rendue :** v4 (étiquette `tp4`)

| Version | TP | Contenu | État |
|---|---|---|---|
| v1 | TP 1 | Servlets, filtres, listeners, données en mémoire | ✅ terminée ([compte rendu](reponses/tp1.md)) |
| v2 | TP 2 | JSP, MVC, JDBC, modules dans MySQL | ✅ terminée ([compte rendu](reponses/tp2.md)) |
| v3 | TP 3 | Maven, JPA, CDI, Enterprise Beans et transactions sur GlassFish | ✅ terminée ([compte rendu](reponses/tp3.md)) |
| v4 | TP 4 | API REST en JSON, page Jakarta Faces, sécurité confiée au serveur | ✅ terminée ([compte rendu](reponses/tp4.md)) |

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

Les comptes sont déclarés dans `securite.SecuriteConfig` (Jakarta Security, mécanisme Basic). Le navigateur
affiche sa propre fenêtre de connexion ; avec curl, on passe `-u identifiant:motdepasse`. Pour changer de
compte, ouvrir une fenêtre privée (le navigateur garde les identifiants Basic jusqu'à sa fermeture).

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `D130000101` | `salma2026` | `etudiant` (GI) |
| `D130000102` | `ahmed2026` | `etudiant` (GM), pour tester R1 |
| `D130000103` | `youssef2026` | `etudiant` (GI), inscrit en M231 et M232 au départ |
| `D130000104` | `hajar2026` | `etudiant` (GI), inscrite en M233 au départ |
| `admin` | `admin2026` | `admin` |

M233 est complet dès le départ (pour tester R3 et R4).

## Plan des URL

**Pages** (après `/inscript`)

| URL | Méthodes | Accès (contraintes de `web.xml`) |
|---|---|---|
| `/modules`, `/modules/M231` | GET | tous |
| `/recherche?q=...` | GET | tous |
| `/etudiant/dossier` | GET | `etudiant` |
| `/etudiant/panier` | GET, POST | `etudiant` |
| `/etudiant/semestre` | POST | `etudiant` |
| `/etudiant/catalogue.xhtml` | GET, POST (Faces, AJAX) | `etudiant` |
| `/admin/inscrits`, `?code=M231` | GET | `admin` |
| `/admin/maintenance` | POST | `admin` |
| `/admin/modules/nouveau` | GET, POST | `admin` |
| `/admin/modules/supprimer` | POST | `admin` |
| `/rapport` | GET | `admin` |

**API REST** (après `/inscript/api`, en JSON, erreurs comprises)

| Verbe | URL | Réponses | Accès |
|---|---|---|---|
| GET | `/modules?filiere=GI` | 200 | tous |
| GET | `/modules/{code}` | 200, 404 | tous |
| POST | `/modules` | 201 + Location, 400, 409 | `admin` |
| DELETE | `/modules/{code}` | 204, 404 | `admin` |
| GET | `/etudiants/{cne}/inscriptions` | 200, 403, 404 | l'étudiant lui-même, ou l'admin |
| POST | `/inscriptions` | 201, 403, 409 | l'étudiant, pour lui-même |
| DELETE | `/inscriptions/{cne}/{code}` | 204, 403, 404 | `admin` (`@RolesAllowed`) |

Exemple (invite de commandes de Windows) :
```
curl -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000101\",\"code\":\"M231\"}" http://localhost:8080/inscript/api/inscriptions
```
Tous les appels de vérification du TP 4 sont dans [`reponses/tp4_verification.bat`](reponses/tp4_verification.bat).

## Ce qui fonctionne

**Version 4 (TP 4)**
- API REST (Jakarta REST, `@ApplicationPath("/api")`) : `ModuleResource`, `EtudiantResource`,
  `InscriptionResource` ; des records en entrée et en sortie, jamais une entité ; toutes les erreurs en JSON
  `{"erreur": "..."}`, y compris les 401 et 403 prononcés par le serveur (page d'erreur `/erreur-acces`).
- `InscriptionExceptionMapper` (refus métier → 409) et `AccesRefuseMapper` (`EJBAccessException` → 403) ;
  aucun `try/catch` dans les ressources.
- `InscriptionService.desinscrire` (`@RolesAllowed("admin")`) : supprime l'inscription et rend la place, dans
  une transaction.
- Page Jakarta Faces `/etudiant/catalogue.xhtml` (bean `Catalogue`, `@Named @ViewScoped`) : filtre par semestre
  en AJAX, inscription d'un clic, message dans `h:messages`.
- Jakarta Security : mécanisme Basic, comptes en mémoire (identifiant = CNE), rôles `admin` et `etudiant` ;
  contraintes dans `web.xml` ; R6 vérifiée dans l'API avec `SecurityContext`.
- `IdentiteFilter` recopie l'identité donnée par le serveur dans la session : dossier, panier et compteur de
  connectés fonctionnent comme avant.
- Les 17 appels de vérification du cahier donnent tous le code attendu.

**Version 3 (TP 3), toujours en place**
- Projet Maven, une seule dépendance (`jakarta.jakartaee-api` 11.0.0, `provided`) ; `WEB-INF/lib` vide ;
  `inscript.war` déployé sur GlassFish par le profil `glassfish` (dossier `autodeploy`).
- La base déclarée dans le serveur (pool `InscriptPool`, ressource `jdbc/inscript`) ; `persistence.xml` sur
  `jdbc/inscript`, avec le SQL envoyé par JPA affiché dans le journal.
- Les entités `Module` (avec `@Version`), `Etudiant` et `Inscription`, reliées par `@ManyToOne` et
  `@OneToMany(mappedBy = ...)`.
- `ModuleDaoJpa` (`@ApplicationScoped`, `@Transactional`) derrière l'interface `ModuleDao` ; `@Inject` dans toutes
  les servlets et dans `DemarrageListener`.
- `InscriptionService` (`@Stateless`) : dossier, inscrits, `inscrire` (R1 à R3) et
  `inscrireAuSemestre` (R4, tout ou rien) ; `InscriptionException` avec `@ApplicationException(rollback = true)`.
- Bouton « S'inscrire à tout le semestre N » dans le dossier ; message flash du résultat ou du refus.
- La dernière place protégée par le verrouillage optimiste : la rafale donne 1 inscrit, 0 place et des refus
  clairs (« M299 vient d'être modifié par une autre inscription : réessayez »), sans réponse 500.

**Versions 1 et 2, toujours en place**
- MVC : servlets contrôleurs et vues JSP dans `WEB-INF/vues` ; `<c:out>` partout ; création et suppression de
  modules contrôlées.
- Une servlet pour `/modules` et `/modules/*` ; 404 explicites ; recherche par forward et sendRedirect.
- Panier en session, validation en Post/Redirect/Get avec message flash ; cookie `derniereFiliere` ; compteur
  d'étudiants connectés.
- Filtres `JournalFilter` et `MaintenanceFilter` déclarés dans `web.xml`. Au TP 4, la page `/connexion`,
  `AuthFilter` et `AdminFilter` ont été remplacés par la sécurité du serveur (contraintes de `web.xml`).

## Ce qui manque ou ne fonctionne pas

- Mécanisme Basic : pas de bouton de déconnexion (il faut fermer le navigateur), et les pages publiques comme
  `/modules` ne savent pas qui est connecté (le navigateur n'y envoie pas les identifiants).
- Les comptes sont déclarés en clair dans `SecuriteConfig` (et la colonne `etudiant.mot_de_passe` du TP 3 n'est
  plus utilisée).
- Extensions facultatives du TP 4 non réalisées : WebSocket, JMS, `@DatabaseIdentityStoreDefinition` avec mots de
  passe hachés, Jakarta Data.
- Extensions facultatives des TP 1 à 3 non réalisées : `/catalogue.csv`, modification d'un module, intercepteur
  `@Journalise`, `JOIN FETCH`, `@Singleton @Startup`.

## Organisation du dépôt

```
pom.xml                                    projet Maven (une dépendance, profil glassfish)
sql/inscript_ensa_s4.sql                   la base du TP 3 (module, etudiant, inscription)
sql/mots_de_passe_tp3.sql                  les mots de passe des étudiants
sql/inscript_ensa.sql                      la base du TP 2 (historique)
src/main/java/ma/ensaf/inscript/
    model/    entités Module, Etudiant, Inscription
    dao/      ModuleDao, ModuleDaoJpa
    service/  InscriptionService, InscriptionException, ControleModule
    rest/     ApiApplication, ressources REST, records (DTO), ExceptionMapper
    jsf/      Catalogue (bean de la page Faces)
    securite/ SecuriteConfig, IdentiteFilter, ErreurAccesServlet
    web/      servlets contrôleurs, LigneInscrits, listeners
    filtre/   JournalFilter, MaintenanceFilter
    outils/   Rafale (test de concurrence, identifiants Basic)
src/main/resources/META-INF/persistence.xml
src/main/webapp/
    etudiant/catalogue.xhtml   la page Jakarta Faces
    WEB-INF/web.xml, WEB-INF/beans.xml
    WEB-INF/vues/              entete.jspf, pied.jspf et une vue JSP par page
reponses/tp1.md ... reponses/tp4.md          comptes rendus
reponses/tp4_verification.bat                les appels curl de vérification du TP 4, et leur sortie (.txt)
reponses/captures/tp1/ ... tp4/
```
