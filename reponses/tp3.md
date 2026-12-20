<div align="center">

# Inscript'ENSA — Compte rendu du TP 3

## Persistance et métier : JPA, CDI et transactions

**M231 · Technologie Jakarta EE et frameworks avancés**
École Nationale des Sciences Appliquées de Fès — Université Sidi Mohamed Ben Abdellah
Année universitaire 2026-2027

| Membres du groupe |
|:---:|
| Samih Imane |
| Lakhdim Fatima Zahra |
| Faiz Mohammed |

Enseignant : Nour Eddine Khender · Étiquette Git : `tp3` · Serveur : Eclipse GlassFish 8 + MySQL (XAMPP)

</div>

---

## Table des matières

- [Introduction](#introduction)
- [Point de départ](#point-de-départ)
- [Étape 1 — La base et le serveur](#étape-1--la-base-et-le-serveur)
- [Étape 2 — Le projet Maven sur GlassFish](#étape-2--le-projet-maven-sur-glassfish)
- [Étape 3 — Les entités et le DAO JPA](#étape-3--les-entités-et-le-dao-jpa)
- [Étape 4 — Le service métier](#étape-4--le-service-métier)
- [Étape 5 — Plus rien en mémoire](#étape-5--plus-rien-en-mémoire)
- [Étape 6 — La dernière place, avec une transaction](#étape-6--la-dernière-place-avec-une-transaction)
- [Questions](#questions)
- [Rendu du TP 3](#rendu-du-tp-3)
- [Conclusion](#conclusion)

---

## Introduction

La version 2 a laissé deux problèmes ouverts, mesurés aux questions Q7 et Q8 du TP 2 : les étudiants et les
inscriptions vivaient encore en mémoire, et rien ne garantissait qu'une inscription et sa place retirée
réussissent ensemble. La **version 3** passe sur **GlassFish**, le serveur Jakarta EE complet :

- **JPA** remplace JDBC : trois entités (`Module`, `Etudiant`, `Inscription`) sur trois tables, et plus une ligne
  de SQL écrite à la main ;
- **CDI** remplace l'assemblage à la main : les servlets reçoivent le DAO et le service par `@Inject` ;
- un **Enterprise Bean** `@Stateless` porte les règles R1 à R4 : chacune de ses méthodes est une **transaction**,
  qui réussit entièrement ou pas du tout ;
- la dernière place est protégée par le **verrouillage optimiste** (`@Version`) ;
- le projet est construit par **Maven** et déployé sur GlassFish ; la base est déclarée **dans le serveur**
  (pool `InscriptPool`, ressource `jdbc/inscript`), plus dans `web.xml`.

Toutes les données sont dans MySQL ; seul le panier reste en session.

### Architecture de la version 3

```
                         GlassFish 8 · transactions, injection, pool de connexions
Navigateur ─► Filtres ─► Servlets ──@Inject──► InscriptionService (@Stateless, R1 à R4)
                            │                         │
                            │ @Inject                 │ EntityManager
                            ▼                         ▼
                      ModuleDaoJpa ──EntityManager──► EclipseLink ──► pool jdbc/inscript ──► MySQL
                    (@ApplicationScoped)                                           module, etudiant, inscription
```

| Paquetage | Classes |
|---|---|
| `ma.ensaf.inscript.model` | les entités `Module`, `Etudiant`, `Inscription` |
| `ma.ensaf.inscript.dao` | `ModuleDao` (interface), `ModuleDaoJpa` |
| `ma.ensaf.inscript.service` | `InscriptionService`, `InscriptionException` |
| `ma.ensaf.inscript.web` | les servlets contrôleurs (dont la nouvelle `SemestreServlet`), `LigneInscrits`, `DemarrageListener`, `PresenceListener` |
| `ma.ensaf.inscript.filtre` | `JournalFilter`, `MaintenanceFilter`, `AuthFilter`, `AdminFilter` (inchangés) |
| `ma.ensaf.inscript.outils` | `Rafale` |
| `src/main/resources/META-INF` | `persistence.xml` |
| `src/main/webapp/WEB-INF` | `web.xml`, `beans.xml`, `vues/` |

Ont disparu : `Donnees`, `InscriptionRefusee`, `ModuleDaoJdbc`, `DaoException`, `EssaiDao`, et le dossier
`WEB-INF/lib`.

---

## Point de départ

- Notre version 2, au commit étiqueté `tp2`.
- Eclipse GlassFish 8.0.5 installé dans `C:\glassfish8`, avec le JDK 21.
- Le script de la base de la séance 4, enregistré dans le dépôt sous
  [`sql/inscript_ensa_s4.sql`](../sql/inscript_ensa_s4.sql), et le projet de démonstration de la séance 4
  comme modèle pour `pom.xml`, `persistence.xml` et `beans.xml`.

---

## Étape 1 — La base et le serveur

### Ce qui est demandé

Remplacer la base par celle de la séance 4 (colonne `version` dans `module`, tables `etudiant` et `inscription`
avec quatre étudiants et trois inscriptions), ajouter les mots de passe des étudiants, arrêter Tomcat et
démarrer GlassFish.

### Réalisation

Le script [`sql/inscript_ensa_s4.sql`](../sql/inscript_ensa_s4.sql) est exécuté dans phpMyAdmin, onglet SQL.
Les trois tables :

```sql
CREATE TABLE module (
    code      VARCHAR(10)  NOT NULL PRIMARY KEY,
    intitule  VARCHAR(100) NOT NULL,
    filiere   VARCHAR(10)  NOT NULL,
    semestre  INT          NOT NULL,
    places    INT          NOT NULL,
    version   INT          NOT NULL DEFAULT 0          -- pour le verrouillage optimiste (@Version)
);

CREATE TABLE etudiant (
    id       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cne      VARCHAR(10)  NOT NULL UNIQUE,
    nom      VARCHAR(50)  NOT NULL,
    prenom   VARCHAR(50)  NOT NULL,
    filiere  VARCHAR(10)  NOT NULL
);

CREATE TABLE inscription (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    etudiant_id       BIGINT       NOT NULL,
    module_code       VARCHAR(10)  NOT NULL,
    date_inscription  DATE         NOT NULL,
    CONSTRAINT fk_inscription_etudiant FOREIGN KEY (etudiant_id) REFERENCES etudiant (id),
    CONSTRAINT fk_inscription_module   FOREIGN KEY (module_code) REFERENCES module (code),
    CONSTRAINT uq_inscription UNIQUE (etudiant_id, module_code)
);
```

Les six modules, les quatre étudiants, et les trois inscriptions de départ :

```sql
INSERT INTO inscription (etudiant_id, module_code, date_inscription) VALUES
    ((SELECT id FROM etudiant WHERE cne = 'D130000103'), 'M231', '2026-09-15'),   -- Youssef
    ((SELECT id FROM etudiant WHERE cne = 'D130000103'), 'M232', '2026-09-15'),   -- Youssef
    ((SELECT id FROM etudiant WHERE cne = 'D130000104'), 'M233', '2026-09-16');   -- Hajar
```

Puis, connectés en **root** (l'utilisateur `inscript` n'a pas le droit de modifier une table), les mots de passe
([`sql/mots_de_passe_tp3.sql`](../sql/mots_de_passe_tp3.sql)) :

```sql
USE inscript_ensa;
ALTER TABLE etudiant ADD mot_de_passe VARCHAR(100) NOT NULL DEFAULT '';
UPDATE etudiant SET mot_de_passe = 'salma2026'   WHERE cne = 'D130000101';
UPDATE etudiant SET mot_de_passe = 'ahmed2026'   WHERE cne = 'D130000102';
UPDATE etudiant SET mot_de_passe = 'youssef2026' WHERE cne = 'D130000103';
UPDATE etudiant SET mot_de_passe = 'hajar2026'   WHERE cne = 'D130000104';
```

Tomcat est arrêté dans Eclipse (les deux serveurs utilisent le port 8080), puis GlassFish est démarré :

```
cd C:\glassfish8\bin
asadmin start-domain --verbose
```

La base est ensuite déclarée **une seule fois** dans le serveur, comme en séance 4 : le pilote MySQL est copié
dans le domaine, le serveur redémarré, puis le pool et la ressource JDBC créés.

```
> asadmin add-library mysql-connector-j-8.3.0.jar
Command add-library executed successfully.

> asadmin restart-domain
Command restart-domain executed successfully.

> asadmin create-jdbc-connection-pool --restype javax.sql.DataSource ^
    --datasourceclassname com.mysql.cj.jdbc.MysqlDataSource ^
    --property user=inscript:password=inscript2026:serverName=localhost:databaseName=inscript_ensa ^
    InscriptPool
JDBC connection pool InscriptPool created successfully.
Command create-jdbc-connection-pool executed successfully.

> asadmin ping-connection-pool InscriptPool
Command ping-connection-pool executed successfully.

> asadmin create-jdbc-resource --connectionpoolid InscriptPool jdbc/inscript
JDBC resource jdbc/inscript created successfully.
Command create-jdbc-resource executed successfully.

> asadmin list-jdbc-resources
jdbc/__TimerPool
jdbc/__default
jdbc/inscript
Command list-jdbc-resources executed successfully.
```

### Résultat

✔ **Point de contrôle :** `asadmin ping-connection-pool InscriptPool` répond
`Command ping-connection-pool executed successfully.` : GlassFish atteint MySQL avec l'utilisateur `inscript`.
phpMyAdmin montre les trois tables et la colonne `mot_de_passe`.

| Les trois tables | La table `etudiant` et sa colonne `mot_de_passe` |
|:---:|:---:|
| ![](captures/tp3/03_phpmyadmin_trois_tables.png) | ![](captures/tp3/04_phpmyadmin_etudiant_mot_de_passe.png) |

---

## Étape 2 — Le projet Maven sur GlassFish

### Ce qui est demandé

Faire du projet un projet Maven qui produit `inscript.war` avec une seule dépendance, vider `WEB-INF/lib`,
ajouter `beans.xml`, et déployer sur GlassFish par le dossier `autodeploy`.

### Réalisation

Dans Eclipse, le projet est converti (**clic droit → Configure → Convert to Maven Project**, packaging `war`) ;
nos dossiers `src/main/java` et `src/main/webapp` ne bougent pas, car ils suivaient déjà l'organisation Maven.
Le [`pom.xml`](../pom.xml) est remplacé par celui de la séance 4, en version 3.0 :

```xml
<groupId>ma.ensaf</groupId>
<artifactId>inscript</artifactId>
<version>3.0</version>
<packaging>war</packaging>

<properties>
    <maven.compiler.release>21</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <glassfish.autodeploy>C:/glassfish8/glassfish/domains/domain1/autodeploy</glassfish.autodeploy>
</properties>

<dependencies>
    <dependency> <!-- l'API Jakarta EE 11, fournie par GlassFish -->
        <groupId>jakarta.platform</groupId>
        <artifactId>jakarta.jakartaee-api</artifactId>
        <version>11.0.0</version>
        <scope>provided</scope>
    </dependency>
</dependencies>

<build>
    <finalName>inscript</finalName> <!-- inscript.war : répond sur /inscript -->
    ...
</build>

<profiles>
    <!-- mvn package -Pglassfish : le WAR est écrit dans le dossier autodeploy -->
    <profile>
        <id>glassfish</id>
        <build>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-war-plugin</artifactId>
                    <configuration>
                        <outputDirectory>${glassfish.autodeploy}</outputDirectory>
                    </configuration>
                </plugin>
            </plugins>
        </build>
    </profile>
</profiles>
```

`WEB-INF/lib` est vidé : GlassFish fournit la JSTL, et le pilote MySQL est déjà installé dans le serveur
(`add-library`). Tomcat est décoché dans **Properties → Targeted Runtimes**. Le fichier
[`WEB-INF/beans.xml`](../src/main/webapp/WEB-INF/beans.xml) de la séance 4 active CDI :

```xml
<beans xmlns="https://jakarta.ee/xml/ns/jakartaee" version="4.1" bean-discovery-mode="annotated">
</beans>
```

Le WAR est construit par **Run As → Maven build…**, Goals `package`, Profiles `glassfish` (en ligne de commande :
`mvn package -Pglassfish`). GlassFish voit le nouveau fichier dans `autodeploy` et déploie l'application seul,
en quelques secondes. Après chaque modification : relancer ce build, attendre le message de déploiement dans le
journal, recharger la page.

### Résultat

✔ **Point de contrôle :** le build réussit, et le journal de GlassFish annonce le déploiement. La version 2,
**encore en JDBC**, fonctionne telle quelle sur GlassFish :

```
WebModule[/inscript] ServletContext.log():>>> Inscript'ENSA demarree : 6 modules dans MySQL (delaiVerificationMs = 0)
inscript was successfully deployed in 1,868 milliseconds.
```

![La version 2 (JDBC) sur GlassFish](captures/tp3/01_v2_jdbc_sur_glassfish.png)

---

## Étape 3 — Les entités et le DAO JPA

### Ce qui est demandé

Déclarer l'unité de persistance, écrire les trois entités sur les tables existantes, réécrire le DAO avec un
`EntityManager`, et injecter le DAO dans les servlets.

### Réalisation

**L'unité de persistance** — [`src/main/resources/META-INF/persistence.xml`](../src/main/resources/META-INF/persistence.xml)
s'appuie sur la source de données du serveur ; l'application ne connaît plus ni l'URL, ni l'utilisateur, ni le
mot de passe :

```xml
<persistence-unit name="inscript">
    <jta-data-source>jdbc/inscript</jta-data-source>
    <exclude-unlisted-classes>false</exclude-unlisted-classes>
    <shared-cache-mode>NONE</shared-cache-mode>
    <properties>
        <property name="eclipselink.logging.logger" value="DefaultLogger"/>
        <property name="eclipselink.logging.level.sql" value="FINE"/>
        <property name="eclipselink.logging.parameters" value="true"/>
    </properties>
</persistence-unit>
```

**Les trois entités** — dans `model`, sur les tables de l'étape 1 :

```java
@Entity
@Table(name = "module")
public class Module {
    @Id
    @Column(length = 10)
    private String code;
    @Column(nullable = false, length = 100)
    private String intitule;
    @Column(nullable = false, length = 10)
    private String filiere;
    private int semestre;
    private int places;

    @Version                                    // verrouillage optimiste (étape 6)
    private int version;

    @OneToMany(mappedBy = "module")             // côté inverse : la clé étrangère est dans inscription
    private List<Inscription> inscriptions = new ArrayList<>();

    public boolean isComplet() { return places <= 0; }   // un calcul, pas une colonne
    ...
}
```

```java
@Entity
@Table(name = "etudiant")
public class Etudiant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // la clé est choisie par MySQL (AUTO_INCREMENT)
    private Long id;
    @Column(nullable = false, unique = true, length = 10)
    private String cne;
    @Column(nullable = false, length = 50)
    private String nom;
    @Column(nullable = false, length = 50)
    private String prenom;
    @Column(nullable = false, length = 10)
    private String filiere;
    @Column(name = "mot_de_passe")                          // le nom de la colonne diffère de l'attribut
    private String motDePasse;
    @OneToMany(mappedBy = "etudiant")
    private List<Inscription> inscriptions = new ArrayList<>();
    ...
}
```

```java
@Entity
@Table(name = "inscription")
public class Inscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "etudiant_id")           // côté propriétaire : la clé étrangère vers etudiant
    private Etudiant etudiant;

    @ManyToOne
    @JoinColumn(name = "module_code")           // la clé étrangère vers module
    private Module module;

    @Column(name = "date_inscription")
    private LocalDate dateInscription;
    ...
}
```

**Le DAO JPA** — [`ModuleDaoJpa`](../src/main/java/ma/ensaf/inscript/dao/ModuleDaoJpa.java) implémente la même
interface `ModuleDao` que `ModuleDaoJdbc` :

```java
@ApplicationScoped      // un bean CDI : créé par le conteneur, une instance pour l'application
@Transactional          // chaque méthode dans une transaction
public class ModuleDaoJpa implements ModuleDao {

    @PersistenceContext
    private EntityManager em;       // fourni par le serveur, relié au pool jdbc/inscript

    public List<Module> findByFiliere(String filiere) {
        return em.createQuery(
                "SELECT m FROM Module m WHERE m.filiere = :filiere ORDER BY m.semestre, m.code", Module.class)
                .setParameter("filiere", filiere)
                .getResultList();
    }

    public Module findByCode(String code) { return em.find(Module.class, code); }   // null si absent

    public void save(Module module) { em.persist(module); }

    public void delete(String code) {
        Module module = em.find(Module.class, code);
        if (module != null) em.remove(module);
    }
    ...
}
```

`prendrePlace` quitte l'interface : retirer une place fait partie d'une inscription, c'est donc le service de
l'étape 4 qui s'en charge, **dans la même transaction** que l'inscription.

**L'injection dans les servlets** — une ligne remplace la lecture de l'attribut de contexte :

```java
// TP 2 : ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
@Inject
private ModuleDao moduleDao;
```

`ModuleDaoJdbc` est supprimé, ainsi que les paramètres `db.*` de `web.xml`.

### Résultat

✔ **Point de contrôle :** le catalogue s'affiche, et pour chaque page le journal de GlassFish montre la requête
envoyée par JPA, avec la valeur du paramètre. Pour `/modules?filiere=GI` :

```
--> GET /inscript/modules
[EL Fine]: sql: ...--SELECT CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION FROM module
                      WHERE (FILIERE = ?) ORDER BY SEMESTRE, CODE
	bind => [GI]
<-- 200 /inscript/modules en 9 ms
```

| Le catalogue lu par JPA | Le catalogue GI |
|:---:|:---:|
| ![](captures/tp3/05_catalogue_jpa.png) | ![](captures/tp3/06_catalogue_GI.png) |

Créer M299 dans l'administration ajoute bien une ligne dans phpMyAdmin. Le journal montre l'`INSERT` produit par
`em.persist` (après le `SELECT` de `findByCode` qui vérifie que le code est libre) :

```
--> POST /inscript/admin/modules/nouveau
SELECT CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION FROM module WHERE (CODE = ?)
	bind => [M299]
INSERT INTO module (CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION) VALUES (?, ?, ?, ?, ?, ?)
	bind => [M299, GI, Module de test (dernière place), 1, 4, 1]
<-- 302 /inscript/admin/modules/nouveau en 31 ms
```

| M299 créé dans l'application | La ligne M299 dans phpMyAdmin |
|:---:|:---:|
| ![](captures/tp3/07_M299_cree.png) | ![](captures/tp3/08_phpmyadmin_M299.png) |

---

## Étape 4 — Le service métier

### Ce qui est demandé

Sortir les règles R1 à R4 de `Donnees` pour les mettre dans un Enterprise Bean sans état, dont chaque méthode
publique est une transaction.

### Réalisation

**L'exception métier** — [`InscriptionException`](../src/main/java/ma/ensaf/inscript/service/InscriptionException.java) :

```java
@ApplicationException(rollback = true)   // arrive telle quelle à la servlet, et annule la transaction
public class InscriptionException extends RuntimeException {
    public InscriptionException(String message) { super(message); }
}
```

**Le service** — [`InscriptionService`](../src/main/java/ma/ensaf/inscript/service/InscriptionService.java),
annoté `@Stateless`, avec ses méthodes `authentifier`, `etudiant`, `inscriptionsDe`, `inscritsA`, `inscrire` et
`inscrireAuSemestre`. Le cœur, partagé par les deux dernières :

```java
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
```

`inscrire` vérifie R2, puis appelle `ajouter` :

```java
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
```

`inscrireAuSemestre` parcourt les modules de la filière de l'étudiant pour ce semestre, ignore ceux où il est
déjà inscrit, et appelle `ajouter` pour chacun, suivi de `em.flush()`. Le premier refus annule tout (R4) :

```java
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
```

Aucune méthode ne contient de `begin`, de `commit` ni de `rollback` : c'est le conteneur qui ouvre la transaction
à l'entrée de la méthode publique, la valide à la sortie, ou l'annule si une `InscriptionException` en sort.

### Résultat

✔ **Point de contrôle :** Salma valide un panier qui contient M231 : « 1 inscription(s) validée(s). ». La table
`inscription` a **une ligne de plus** (id 4 : étudiant 1, M231) et M231 passe de 40 à **39 places**. Le journal
montre, dans la même transaction, l'`UPDATE` du module (avec sa version) et l'`INSERT` de l'inscription :

```
--> POST /inscript/etudiant/panier
SELECT ID, CNE, FILIERE, mot_de_passe, NOM, PRENOM FROM etudiant WHERE (CNE = ?)
	bind => [D130000101]
SELECT CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION FROM module WHERE (CODE = ?)
	bind => [M231]
SELECT COUNT(ID) FROM inscription WHERE ((etudiant_id = ?) AND (module_code = ?))
	bind => [1, M231]
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [39, 1, M231, 0]
INSERT INTO inscription (date_inscription, etudiant_id, module_code) VALUES (?, ?, ?)
	bind => [2026-12-18, 1, M231]
<-- 302 /inscript/etudiant/panier en 17 ms
```

Aucune ligne `update()` dans notre code : l'`UPDATE` vient de `module.setPlaces(...)` sur une entité gérée.

| Dossier de Salma après la validation | Une ligne de plus dans `inscription` | M231 : 39 places |
|:---:|:---:|:---:|
| ![](captures/tp3/09_salma_M231_validee.png) | ![](captures/tp3/10_phpmyadmin_inscription_salma.png) | ![](captures/tp3/11_phpmyadmin_M231_39.png) |

---

## Étape 5 — Plus rien en mémoire

### Ce qui est demandé

Faire passer la connexion, le panier, le dossier et l'administration par le service, ajouter l'inscription à
tout un semestre, et supprimer `Donnees`.

### Réalisation

**La connexion** — `ConnexionServlet` appelle `service.authentifier`. Le compte admin reste vérifié par la
servlet, avec un mot de passe lu dans `web.xml` (au TP 4, le serveur s'en chargera) :

```xml
<context-param>
    <param-name>admin.motDePasse</param-name>
    <param-value>admin2026</param-value>
</context-param>
```

```java
@Inject
private InscriptionService service;
...
boolean admin = "admin".equals(identifiant)
        && motDePasse != null
        && motDePasse.equals(getServletContext().getInitParameter("admin.motDePasse"));
boolean etudiant = !admin && service.authentifier(identifiant, motDePasse) != null;
```

**La validation du panier** — un appel à `service.inscrire` par code, donc une transaction par module. Un refus
n'arrête pas les autres, et le message flash est le même qu'au TP 1 :

```java
for (String c : panier) {
    try {
        service.inscrire(cne, c);       // une transaction par module
        validees++;
    } catch (InscriptionException e) {
        refus.add(e.getMessage());      // R1 à R3 : un refus n'arrête pas les autres
    } catch (EJBException e) {
        ...                             // la dernière place (étape 6)
    }
}
```

**Le dossier** — `DossierServlet` lit l'étudiant, ses inscriptions et les semestres de sa filière par le
service. La vue affiche un bouton par semestre :

```jsp
<c:forEach var="s" items="${semestres}">
  <form action="<c:url value='/etudiant/semestre'/>" method="post" style="display:inline;">
    <input type="hidden" name="semestre" value="${s}">
    <input type="submit" value="S'inscrire à tout le semestre ${s}">
  </form>
</c:forEach>
```

**L'inscription à tout un semestre** — la nouvelle
[`SemestreServlet`](../src/main/java/ma/ensaf/inscript/web/SemestreServlet.java) reçoit le POST, appelle
`inscrireAuSemestre`, dépose le résultat en message flash et redirige vers le dossier :

```java
@WebServlet("/etudiant/semestre")
public class SemestreServlet extends HttpServlet {
    @Inject
    private InscriptionService service;

    protected void doPost(HttpServletRequest req, HttpServletResponse resp) ... {
        ...
        String flash;
        try {
            int semestre = Integer.parseInt(req.getParameter("semestre"));
            int n = service.inscrireAuSemestre(cne, semestre);       // une transaction : tout ou rien
            flash = n + " inscription(s) au semestre " + semestre;
        } catch (NumberFormatException e) {
            flash = "Semestre invalide";
        } catch (InscriptionException e) {
            flash = e.getMessage();                                  // le refus, et rien n'a été gardé
        } catch (EJBException e) {
            log("Inscription de " + cne + " au semestre annulée par le conteneur", e);
            flash = "Un module de ce semestre vient d'être modifié par une autre inscription : réessayez";
        }
        session.setAttribute("flash", flash);
        resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
    }
}
```

**L'administration** — inscrits par module, création et suppression passent par `moduleDao` et
`service.inscritsA`.

**`Donnees` est supprimée.** `DemarrageListener` n'assemble plus rien : il ne reste que les messages de démarrage
et d'arrêt.

```java
@WebListener
public class DemarrageListener implements ServletContextListener {
    @Inject
    private ModuleDao moduleDao;

    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().log(">>> Inscript'ENSA demarree : "
                + moduleDao.findAll().size() + " modules dans MySQL (JPA)");
    }
    ...
}
```

### Résultat

✔ **Point de contrôle — Hajar au semestre 3 :** « **2 inscription(s) au semestre 3** » (elle était déjà en
M233). Son dossier montre M231, M232 et M233.

| Le dossier de Hajar et ses boutons | Après « S'inscrire à tout le semestre 3 » |
|:---:|:---:|
| ![](captures/tp3/12_dossier_hajar_boutons.png) | ![](captures/tp3/13_hajar_semestre_3.png) |

✔ **Point de contrôle — Salma au semestre 3 :** « **M233 est complet** ». Salma était déjà en M231 (étape 4) :
le service ignore M231, inscrit M232, puis refuse M233, et **toute la transaction est annulée**. Dans
phpMyAdmin, ni M231 (38) ni M232 (34) n'ont perdu de place pour elle, et la table `inscription` n'a aucune ligne
de plus : les captures avant et après sont identiques.

| Dossier de Salma : « M233 est complet » | `module` avant | `module` après |
|:---:|:---:|:---:|
| ![](captures/tp3/15_salma_semestre_3_refuse.png) | ![](captures/tp3/14_phpmyadmin_module_avant_salma.png) | ![](captures/tp3/16_phpmyadmin_module_apres_salma.png) |

![La table inscription après le refus : aucune ligne pour Salma en M232](captures/tp3/17_phpmyadmin_inscription_apres_salma.png)

L'administration lit tout dans la base ; la suppression d'un module qui a des inscrits est toujours refusée :

| Inscrits par module | Inscrits à M231 | « M231 a des inscrits : suppression refusée » |
|:---:|:---:|:---:|
| ![](captures/tp3/18_admin_inscrits.png) | ![](captures/tp3/19_admin_inscrits_M231.png) | ![](captures/tp3/20_admin_suppression_M231_refusee.png) |

✔ **Après un redémarrage de GlassFish** (`asadmin restart-domain`), tout est toujours là : le dossier de Hajar
a ses trois inscriptions, et l'administration montre les mêmes inscrits et les mêmes places. Contrairement au
TP 2 (Q7), il n'y a plus d'incohérence entre les places et les inscriptions, car les deux sont dans la base.

| Dossier de Hajar après le redémarrage | Administration après le redémarrage |
|:---:|:---:|
| ![](captures/tp3/21_apres_redemarrage_dossier_hajar.png) | ![](captures/tp3/22_apres_redemarrage_admin.png) |

---

## Étape 6 — La dernière place, avec une transaction

### Ce qui est demandé

Rejouer la rafale du TP 1 sur M299 (1 place), sans `synchronized` ni `UPDATE` conditionnel, avec le seul
`@Version` ; rattraper l'échec du perdant et lui afficher un message clair ; puis rejouer sans `@Version`.

### Réalisation

M299 est créé avec 1 place (étape 3). Dans `ajouter`, juste avant `module.setPlaces(...)`, nous avons ajouté
**temporairement** `Thread.sleep(200)` pour élargir la fenêtre de la course, comme au TP 1.

Le perdant reçoit une `OptimisticLockException`, que le conteneur enveloppe dans une `jakarta.ejb.EJBException`.
La validation du panier la rattrape :

```java
} catch (EJBException e) {
    // Verrouillage optimiste : une autre inscription a modifié le module entre-temps
    // (OptimisticLockException, enveloppée par le conteneur dans une EJBException)
    log(">>> Validation de " + c + " par " + cne + " annulée : " + causeRacine(e));
    refus.add(c + " vient d'être modifié par une autre inscription : réessayez");
}
```

[`outils.Rafale`](../src/main/java/ma/ensaf/inscript/outils/Rafale.java) connecte Salma, Youssef et Hajar, met
M299 dans chaque panier, puis lance les trois validations en même temps. Nous lui avons ajouté l'affichage du
code HTTP de chaque validation et du message que chaque étudiant lit ensuite dans son dossier.

### Résultat avec `@Version`

```
D130000101 : HTTP 302 -> 0 inscription(s) validée(s). Refusées : M299 vient d'être modifié par une autre inscription : réessayez
D130000103 : HTTP 302 -> 1 inscription(s) validée(s).
D130000104 : HTTP 302 -> 0 inscription(s) validée(s). Refusées : M299 vient d'être modifié par une autre inscription : réessayez
```

M299 finit avec **1 inscrit (Youssef) et 0 place**, et les trois réponses sont des redirections (302) : **aucune
réponse 500**. Le journal montre les trois transactions qui envoient le même `UPDATE`, chacune avec la version
qu'elle a lue (1). La première passe et fait passer la version à 2 ; pour les deux autres, la condition
`VERSION = 1` ne correspond plus à aucune ligne :

```
--> POST /inscript/etudiant/panier          (×3, en même temps)
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [0, 2, M299, 1]
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [0, 2, M299, 1]
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [0, 2, M299, 1]
[EL Warning]: ...--Exception [EclipseLink-5006]: org.eclipse.persistence.exceptions.OptimisticLockException
Exception Description: The object [ma.ensaf.inscript.model.Module@334bb3a0] cannot be updated because it has
changed or been deleted since it was last read.
[EL Warning]: ...--Exception [EclipseLink-5006]: org.eclipse.persistence.exceptions.OptimisticLockException
Exception Description: The object [ma.ensaf.inscript.model.Module@5cea0873] cannot be updated because it has
changed or been deleted since it was last read.
PanierServlet: >>> Validation de M299 par D130000104 annulée : jakarta.persistence.OptimisticLockException
<-- 302 /inscript/etudiant/panier en 296 ms
```

Les deux transactions perdantes sont annulées : leur `INSERT INTO inscription` disparaît avec elles.

| M299 : 1 inscrit, 0 place | La table `module` après la rafale |
|:---:|:---:|
| ![](captures/tp3/40_rafale_avec_version_inscrits_M299.png) | ![](captures/tp3/41_rafale_avec_version_phpmyadmin.png) |

### Résultat sans `@Version`

`@Version` est mis en commentaire dans `Module`, M299 remis à 1 place et ses inscriptions supprimées dans
phpMyAdmin, puis la rafale rejouée :

```
D130000101 : HTTP 302 -> 1 inscription(s) validée(s).
D130000103 : HTTP 302 -> 1 inscription(s) validée(s).
D130000104 : HTTP 302 -> 1 inscription(s) validée(s).
```

M299 finit avec **3 inscrits pour 1 place** (et 0 place restante). L'`UPDATE` ne contient plus de condition sur
la version : chaque transaction écrit `PLACES = 0` sans savoir qu'une autre l'a déjà fait (mise à jour perdue).

```
UPDATE module SET PLACES = ? WHERE (CODE = ?)
	bind => [0, M299]
UPDATE module SET PLACES = ? WHERE (CODE = ?)
	bind => [0, M299]
UPDATE module SET PLACES = ? WHERE (CODE = ?)
	bind => [0, M299]
```

| M299 : 3 inscrits, 0 place | Les trois inscriptions dans phpMyAdmin |
|:---:|:---:|
| ![](captures/tp3/42_rafale_sans_version_inscrits_M299.png) | ![](captures/tp3/43_rafale_sans_version_phpmyadmin.png) |

`@Version` a ensuite été remis et le `Thread.sleep` retiré. Avec le code final, M299 remis à 1 place sans
inscrit, la rafale donne de nouveau 1 inscrit, 0 place et deux refus avec le message.

✔ **Point de contrôle :** avec `@Version`, sans `synchronized` ni `UPDATE` conditionnel, M299 finit avec
**1 inscrit et 0 place**, et **aucune réponse 500**.

| Version de la protection | Inscrits M299 | Places | Réponses |
|---|:---:|:---:|---|
| `@Version`, délai 200 ms | **1** | 0 | 3 × 302, deux refus « vient d'être modifié… réessayez » |
| sans `@Version`, délai 200 ms | **3** | 0 | 3 × 302, trois inscriptions validées |
| `@Version`, code final (sans délai) | **1** | 0 | 3 × 302, deux refus « vient d'être modifié… réessayez » |

---

## Questions

**Q1 — Que fait la portée `provided` ? Que contiendrait `inscript.war` sans elle, et pourquoi serait-ce un problème sur GlassFish ?**

`provided` dit à Maven : « cette bibliothèque est nécessaire **pour compiler**, mais le serveur la fournira à
l'exécution ». Maven compile nos classes avec l'API Jakarta EE, mais ne la copie pas dans le WAR.

Nous avons construit le projet une seconde fois, dans une copie, avec la portée `compile` (la portée par défaut,
celle qu'on obtient en retirant `provided`) :

| Portée | Taille de `inscript.war` | `WEB-INF/lib` |
|---|---:|---|
| `provided` (notre projet) | 52 909 octets | vide |
| `compile` | 2 702 997 octets | **33 jar** : `jakarta.jakartaee-api-11.0.0.jar`, `jakarta.servlet-api-6.1.0.jar`, `jakarta.persistence-api-3.2.0.jar`, `jakarta.ejb-api-4.0.1.jar`, `jakarta.enterprise.cdi-api-4.1.0.jar`, `jakarta.transaction-api-2.0.1.jar`... |

Sans `provided`, le WAR est **cinquante fois plus lourd** et contient une **seconde copie** des classes que
GlassFish possède déjà (`jakarta.servlet.*`, `jakarta.persistence.*`, `jakarta.ejb.*`...). Ce sont des
**interfaces de spécification**, sans implémentation : GlassFish fournit les siennes (EclipseLink pour JPA, Weld
pour CDI). Deux copies de la même classe chargées par deux chargeurs de classes différents ne sont pas la même
classe pour la JVM : selon l'ordre de chargement, on obtient des `ClassCastException`, des `LinkageError`, ou
des annotations que le conteneur ne reconnaît plus. Des versions différentes de l'API entre le WAR et le serveur
causent aussi des conflits de versions.

**Q2 — Qui crée `ModuleDaoJpa`, combien d'instances existent, et à quel moment ? Comparez avec le `DemarrageListener` du TP 2.**

C'est le **conteneur CDI** (Weld, dans GlassFish) qui crée `ModuleDaoJpa` : aucun `new ModuleDaoJpa()` dans notre
code. À chaque `@Inject private ModuleDao moduleDao;`, CDI cherche le bean qui implémente `ModuleDao` (il n'y en a
qu'un) et l'injecte. Comme il est `@ApplicationScoped`, il en existe **une seule instance pour toute
l'application**. Les servlets reçoivent un **proxy** client qui renvoie chaque appel vers cette instance unique.
CDI ne crée pas l'instance au déploiement, mais **à la première utilisation**.

Pour le vérifier, nous avons ajouté à `ModuleDaoJpa` une méthode `@PostConstruct`, appelée une fois quand le
conteneur crée l'instance :

```java
@PostConstruct
void creee() {
    Logger.getLogger(ModuleDaoJpa.class.getName()).info(">>> ModuleDaoJpa créée par CDI");
}
```

Dans le journal, à chaque déploiement, on lit dans cet ordre : l'arrêt de l'ancienne application, puis
`>>> ModuleDaoJpa créée par CDI` (déclenché par le premier appel, celui de `DemarrageListener`), puis
`>>> Inscript'ENSA demarree : 6 modules dans MySQL (JPA)`. Ensuite, des dizaines de requêtes (catalogue, paniers,
rafale) passent **sans nouvelle création**. Sur l'ensemble du journal du serveur pendant nos essais, nous
comptons 6 démarrages de l'application, **6 créations** de `ModuleDaoJpa`, et 96 requêtes HTTP : une instance
par démarrage, partagée par toutes les requêtes.

Au TP 2, c'était **notre** `DemarrageListener` qui faisait ce travail à la main au démarrage : il lisait les
paramètres `db.*`, faisait `new ModuleDaoJdbc(url, utilisateur, motDePasse)`, rangeait l'objet dans le contexte,
et chaque servlet devait le relire avec `getServletContext().getAttribute("moduleDao")` puis le convertir.
Il y avait aussi une seule instance, mais l'assemblage, la configuration et la durée de vie étaient notre code.
Avec CDI, le conteneur gère la création, la durée de vie et l'injection ; la configuration de la base est dans le
serveur. Le listener n'assemble plus rien.

**Q3 — Recopiez et commentez le journal SQL de l'inscription de Salma au semestre 3 : quels `INSERT` et `UPDATE` sont envoyés à MySQL, puis que se passe-t-il ? Pourquoi phpMyAdmin ne montre-t-il rien, alors que des `INSERT` ont été envoyés ?**

Salma est déjà inscrite à M231 (étape 4). Le journal du POST `/etudiant/semestre` :

```
--> POST /inscript/etudiant/semestre
SELECT ID, CNE, FILIERE, mot_de_passe, NOM, PRENOM FROM etudiant WHERE (CNE = ?)
	bind => [D130000101]                                     ① l'étudiante
SELECT CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION FROM module
       WHERE ((FILIERE = ?) AND (SEMESTRE = ?)) ORDER BY CODE
	bind => [GI, 3]                                          ② M231, M232, M233
SELECT COUNT(ID) FROM inscription WHERE ((etudiant_id = ?) AND (module_code = ?))
	bind => [1, M231]                                        ③ déjà inscrite : M231 ignoré
SELECT COUNT(ID) FROM inscription WHERE ((etudiant_id = ?) AND (module_code = ?))
	bind => [1, M232]                                        ④ pas encore inscrite à M232
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [33, 2, M232, 1]                                 ⑤ em.flush() : M232 passe à 33 places
INSERT INTO inscription (date_inscription, etudiant_id, module_code) VALUES (?, ?, ?)
	bind => [2026-12-18, 1, M232]                            ⑤ et l'inscription de Salma en M232
SELECT COUNT(ID) FROM inscription WHERE ((etudiant_id = ?) AND (module_code = ?))
	bind => [1, M233]                                        ⑥ M233 : 0 place, refus R3
<-- 302 /inscript/etudiant/semestre en 30 ms
```

Pour M232, `em.flush()` envoie **réellement** à MySQL l'`UPDATE` du module et l'`INSERT` de l'inscription. Pour
M233, `ajouter` lance `InscriptionException("M233 est complet")`. Cette exception sort de la méthode du bean ;
comme elle porte `@ApplicationException(rollback = true)`, le conteneur **annule la transaction** (rollback)
au lieu de la valider. L'`UPDATE` et l'`INSERT` de M232 sont défaits : M232 reste à 34 places, et la servlet
reçoit l'exception telle quelle et affiche son message.

phpMyAdmin ne montre rien parce que ces instructions ont été exécutées **dans une transaction qui n'a jamais été
validée**. `flush()` envoie le SQL, mais ne fait pas de `commit`. Tant qu'une transaction n'est pas validée,
ses modifications ne sont visibles que par **sa propre connexion** : phpMyAdmin utilise une autre connexion, et
InnoDB ne lui montre que des données validées (isolation des transactions). Après le rollback, les lignes
n'existent plus pour personne. Seule trace : le compteur `AUTO_INCREMENT` de `inscription` a été consommé. La
ligne suivante créée dans la table a reçu l'id 8, et non 7.

**Q4 — Remplacez `rollback = true` par `rollback = false` et refaites l'inscription de Salma au semestre 3. Que trouvez-vous dans phpMyAdmin ? Et si l'on retire complètement `@ApplicationException`, que reçoit la servlet ?**

**Avec `rollback = false`** : Salma reçoit le même message, « M233 est complet ». Pourtant, dans phpMyAdmin, une
inscription de Salma en **M232** est apparue (id 8), et M232 est passé de 34 à **33 places**. L'exception
arrive toujours à la servlet, mais le conteneur ne marque plus la transaction pour annulation : il la **valide**
avec tout ce qui a été fait avant le refus. Le « tout ou rien » de R4 est cassé, et l'étudiante croit n'avoir
rien obtenu alors qu'elle est inscrite à un module.

| `rollback = false` : le message | `rollback = false` : Salma inscrite en M232 malgré le refus |
|:---:|:---:|
| ![](captures/tp3/30_q4_rollback_false_salma.png) | ![](captures/tp3/31_q4_rollback_false_phpmyadmin.png) |

**Sans `@ApplicationException`** (après avoir nettoyé la ligne de l'essai précédent) : `InscriptionException`
redevient une simple `RuntimeException`, que le conteneur traite comme une **exception système**. Il annule la
transaction (M232 reste à 34, aucune ligne pour Salma), écrit une trace complète dans le journal, et
**enveloppe** l'exception : la servlet ne reçoit plus une `InscriptionException`, mais une
`jakarta.ejb.EJBException`.

```
A system exception occurred during an invocation on EJB InscriptionService,
    method: public int ma.ensaf.inscript.service.InscriptionService.inscrireAuSemestre(java.lang.String,int)
jakarta.ejb.EJBException
    at com.sun.ejb.containers.EJBContainerTransactionManager.processSystemException(EJBContainerTransactionManager.java:790)
Caused by: ma.ensaf.inscript.service.InscriptionException: M233 est complet
```

Notre `catch (InscriptionException e)` ne la rattrape donc plus. C'est le `catch (EJBException e)`, prévu pour la
dernière place, qui la reçoit, et Salma voit un message faux : « Un module de ce semestre vient d'être modifié
par une autre inscription : réessayez ». Sans ce `catch`, elle aurait eu une erreur 500. Le vrai motif n'est plus
que dans la cause (`getCause()`).

| Sans `@ApplicationException` : message trompeur | La base : rien n'a été gardé |
|:---:|:---:|
| ![](captures/tp3/32_q4_sans_annotation_salma.png) | ![](captures/tp3/33_q4_sans_annotation_phpmyadmin.png) |

`rollback = true` est remis. C'est la seule combinaison qui donne à la fois le bon message et le « tout ou
rien ».

**Q5 — Le résultat de la rafale avec et sans `@Version`. Expliquez le verrouillage optimiste avec la requête `UPDATE` que montre le journal.**

Avec `@Version` : **1 inscrit, 0 place**, deux refus clairs, aucune erreur 500. Sans `@Version` : **3 inscrits
pour 1 place** (détail à l'étape 6).

Les trois transactions lisent M299 au même moment : `places = 1`, `version = 1`. Chacune vérifie R3 (il reste une
place), attend 200 ms, puis retire la place. Au moment de la validation, EclipseLink envoie :

```
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [0, 2, M299, 1]
```

La condition `VERSION = 1` signifie : « ne modifie la ligne que si personne ne l'a modifiée depuis que je l'ai
lue ». La première transaction trouve la ligne en version 1, la passe à `places = 0, version = 2` et valide. Les
deux autres envoient le même `UPDATE`, mais la ligne est désormais en version 2 : **0 ligne modifiée**.
EclipseLink le détecte et lance une `OptimisticLockException`, et le conteneur annule ces transactions, avec leur
`INSERT` d'inscription. Le servlet reçoit une `EJBException` et affiche « M299 vient d'être modifié par une autre
inscription : réessayez ».

On l'appelle **optimiste** parce qu'on ne pose aucun verrou à la lecture : on suppose qu'il n'y aura pas de
conflit, et on le **vérifie au moment d'écrire**. Le perdant doit réessayer ; s'il réessaie, il relira
`places = 0` et sera refusé par R3 avec le message « M299 est complet ».

Sans `@Version`, l'`UPDATE` est `UPDATE module SET PLACES = ? WHERE (CODE = ?)` avec `[0, M299]` : chaque
transaction écrase la valeur sans vérifier que celle qu'elle a lue est toujours vraie. Le résultat (0 place) est
le même, mais trois inscriptions ont été enregistrées : c'est la **mise à jour perdue**.

**Q6 — `synchronized` (TP 1), `UPDATE` conditionnel (TP 2), `@Version` (TP 3) : lesquels protègent encore la dernière place avec deux serveurs devant la même base ? Pourquoi ?**

| Protection | Où est posé le contrôle | Avec deux serveurs |
|---|---|---|
| `synchronized` (TP 1) | dans la JVM, sur un objet Java | **non** |
| `UPDATE ... WHERE places > 0` (TP 2) | dans la base, en une instruction | **oui** |
| `@Version` (TP 3) | dans la base, par la condition `VERSION = ?` | **oui** |

`synchronized` ne protège que les threads d'**une même JVM** : chaque serveur a son propre verrou, et deux
requêtes reçues par deux serveurs différents peuvent prendre la même place en même temps. L'`UPDATE` conditionnel
et `@Version` déplacent le contrôle **dans la base**, qui est partagée. Dans les deux cas, la vérification et la
modification se font dans la même instruction `UPDATE`. MySQL (InnoDB) verrouille la ligne pendant cette
instruction et la réévalue sur la valeur à jour : le deuxième `UPDATE`, qu'il vienne du même serveur ou d'un
autre, ne modifie aucune ligne et le perdant le sait. Avec plusieurs serveurs, seule une protection posée dans la
ressource partagée tient. Le verrouillage optimiste a un avantage de plus : il protège **toute** modification de
l'entité, pas seulement le nombre de places.

**Q7 — Répondez maintenant à la question préparée au TP 2 : comment la transaction règle-t-elle le cas où l'inscription échoue après la place retirée ?**

Au TP 2, `prendrePlace` faisait un `UPDATE` validé immédiatement (auto-commit), puis l'inscription était ajoutée
ailleurs. Si la deuxième opération échouait, la place était perdue sans inscrit en face (Q8 du TP 2).

En version 3, le retrait de la place (`module.setPlaces(...)`) et l'enregistrement de l'inscription
(`em.persist(...)`) se font dans **la même méthode du même Enterprise Bean**, donc dans **la même transaction**,
sur la même connexion. Le conteneur ouvre la transaction à l'entrée de `inscrire` ou de `inscrireAuSemestre` et
fait un **seul `commit`** à la sortie, si aucune exception n'en est sortie. Si l'une des opérations échoue (une
`InscriptionException` avec `rollback = true`, une `OptimisticLockException`, une erreur SQL, une contrainte
violée), le conteneur fait un **`rollback`** : l'`UPDATE` du module et l'`INSERT` de l'inscription sont annulés
**ensemble**. La place n'est jamais retirée sans inscription, ni l'inscription gardée sans place retirée :
c'est l'**atomicité**.

Nous l'avons observé deux fois : quand l'inscription de Salma au semestre 3 est refusée, l'`UPDATE` et
l'`INSERT` déjà envoyés pour M232 sont défaits (Q3) ; dans la rafale, les deux validations perdantes perdent leur
`INSERT` avec leur `UPDATE` (Q5). Le code ne contient ni `commit` ni `rollback` : c'est le conteneur qui
s'en charge.

---

## Rendu du TP 3

**Obligatoire**

- [x] Projet Maven, une seule dépendance (`jakarta.jakartaee-api` 11.0.0, `provided`) ; `inscript.war` déployé sur GlassFish
- [x] Les entités `Module` (avec `@Version`), `Etudiant` et `Inscription`, reliées par `@ManyToOne` et `@OneToMany(mappedBy = ...)` ; `persistence.xml` sur `jdbc/inscript`
- [x] `ModuleDaoJpa` remplace `ModuleDaoJdbc` derrière l'interface ; `@Inject` partout ; `Donnees` supprimée
- [x] `InscriptionService` (`@Stateless`) : `inscrire` (R1 à R3) et `inscrireAuSemestre` (R4) ; `InscriptionException` avec `@ApplicationException(rollback = true)`
- [x] Connexion, panier, dossier, inscription au semestre et administration passent par le service ; plus aucune donnée en mémoire, sauf le panier en session
- [x] La rafale rejouée : M299 n'a jamais plus d'un inscrit, les refusés reçoivent un message clair
- [x] `reponses/tp3.md`, `LISEZMOI.md` à jour, étiquette `tp3`

---

## Conclusion

La version 3 garde les mêmes URL que les versions précédentes, avec en plus l'inscription à tout un semestre.
Toutes ses données sont dans MySQL, et c'est le serveur qui fait le travail technique :

- **JPA** traduit les objets en lignes et écrit le SQL, toujours avec des paramètres (`bind => [...]`) : notre
  DAO tient en quelques lignes et ne contient plus de SQL ;
- **CDI** crée le DAO une seule fois et l'injecte là où il faut ; la configuration de la base est dans le serveur,
  plus dans l'application ;
- **l'Enterprise Bean** fait de chaque opération métier une transaction : une inscription et sa place réussissent
  ou échouent ensemble, et l'inscription à un semestre est « tout ou rien » ;
- **le verrouillage optimiste** protège la dernière place par la base, sans `synchronized`, même avec plusieurs
  serveurs.

Les expériences ont aussi montré les limites de chaque réglage : sans `rollback = true`, une inscription
partielle est validée ; sans `@ApplicationException`, la servlet reçoit une exception enveloppée ; sans
`@Version`, trois étudiants prennent la même place. Le compte admin, lui, est encore vérifié par notre servlet
avec un mot de passe dans `web.xml`, et les mots de passe des étudiants sont en clair : le TP 4 confiera la
sécurité au serveur.
