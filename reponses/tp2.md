<div align="center">

# Inscript'ENSA — Compte rendu du TP 2

## JSP, MVC et JDBC : les modules dans MySQL

**M231 · Technologie Jakarta EE et frameworks avancés**
École Nationale des Sciences Appliquées de Fès — Université Sidi Mohamed Ben Abdellah
Année universitaire 2026-2027

| Membres du groupe |
|:---:|
| Samih Imane |
| Lakhdim Fatima Zahra |
| Faiz Mohammed |

Enseignant : Nour Eddine Khender · Étiquette Git : `tp2` · Serveur : Apache Tomcat 11 + MySQL (XAMPP)

</div>

---

## Table des matières

- [Introduction](#introduction)
- [Point de départ](#point-de-départ)
- [Étape 1 — La base et les bibliothèques](#étape-1--la-base-et-les-bibliothèques)
- [Étape 2 — Le DAO des modules](#étape-2--le-dao-des-modules)
- [Étape 3 — Le DAO dans l'application](#étape-3--le-dao-dans-lapplication)
- [Étape 4 — Les vues JSP](#étape-4--les-vues-jsp)
- [Étape 5 — Créer et supprimer des modules](#étape-5--créer-et-supprimer-des-modules)
- [Étape 6 — La dernière place et l'injection SQL](#étape-6--la-dernière-place-et-linjection-sql)
- [Questions](#questions)
- [Rendu du TP 2](#rendu-du-tp-2)
- [Conclusion](#conclusion)

---

## Introduction

La version 1 fonctionnait, mais elle avait deux défauts mesurés au TP 1 : ses servlets mélangeaient le HTML et la
logique (plus d'une centaine de `out.println`), et ses données disparaissaient à chaque redémarrage. La
**version 2** corrige les deux :

- le HTML part dans des **vues JSP** rangées dans `WEB-INF/vues`, et les servlets deviennent des **contrôleurs** (MVC) ;
- les modules entrent dans **MySQL**, derrière un **DAO** JDBC : un module créé dans l'application apparaît dans
  phpMyAdmin et survit au redémarrage de Tomcat ;
- toute requête SQL passe par un `PreparedStatement` : l'injection SQL échoue ;
- la dernière place est protégée **par la base elle-même**, sans `synchronized`.

Les URL et les fonctionnalités restent celles de la version 1. Les étudiants et les inscriptions restent en
mémoire, dans `Donnees`.

### Architecture de la version 2

```
Navigateur ─► Filtres (inchangés) ─► Servlet contrôleur ──1. appelle──► ModuleDao (interface)
                                           │                                 │
                                           │ 2. forward                      ▼
                                           ▼                           ModuleDaoJdbc ── PreparedStatement ──► MySQL
                                     Vue JSP (WEB-INF/vues)                                                (table module)
                                           │ 3. HTML
                                           ▼
                                       Navigateur          Donnees : étudiants et inscriptions (en mémoire)
```

| Paquetage | Classes |
|---|---|
| `ma.ensaf.inscript.dao` | `DaoException`, `ModuleDao`, `ModuleDaoJdbc` |
| `ma.ensaf.inscript.model` | `Module`, `Etudiant`, `Donnees`, `InscriptionRefusee` |
| `ma.ensaf.inscript.web` | les servlets contrôleurs, `SupprimerModuleServlet`, `LigneInscrits`, `DemarrageListener`, `PresenceListener` |
| `ma.ensaf.inscript.filtre` | `JournalFilter`, `MaintenanceFilter`, `AuthFilter`, `AdminFilter` (inchangés) |
| `ma.ensaf.inscript.outils` | `EssaiDao`, `Rafale` |
| `src/main/webapp/WEB-INF/vues` | `entete.jspf`, `pied.jspf` et une vue JSP par page |

---

## Point de départ

- Notre version 1, au commit étiqueté `tp1`.
- Le script [`sql/inscript_ensa.sql`](../sql/inscript_ensa.sql) de la séance 3.
- Le projet de démonstration de la séance 3, qui sert de modèle pour le DAO et les vues.

---

## Étape 1 — La base et les bibliothèques

### Ce qui est demandé

Créer la base `inscript_ensa`, la table `module` avec les six modules de départ, et un utilisateur dédié
`inscript` / `inscript2026` qui n'a que les droits de lire et d'écrire dans cette base. Déposer la JSTL et le
pilote JDBC dans `WEB-INF/lib`, car Tomcat ne les fournit pas.

### Réalisation

MySQL est démarré dans XAMPP, puis le script est exécuté dans phpMyAdmin, onglet SQL :

```sql
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS inscript_ensa
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE inscript_ensa;

DROP TABLE IF EXISTS module;
CREATE TABLE module (
    code      VARCHAR(10)  NOT NULL PRIMARY KEY,
    intitule  VARCHAR(200) NOT NULL,
    filiere   VARCHAR(10)  NOT NULL,
    semestre  INT          NOT NULL,
    places    INT          NOT NULL
);

INSERT INTO module (code, intitule, filiere, semestre, places) VALUES
    ('M231', 'Technologie Jakarta EE et frameworks avancés', 'GI', 3, 40),
    ('M232', 'Bases de données avancées et NoSQL',           'GI', 3, 35),
    ('M233', 'Réseaux et sécurité',                          'GI', 3, 0),
    ('M241', 'Intelligence artificielle',                    'GI', 4, 30),
    ('M311', 'Mécanique des fluides',                        'GM', 3, 25),
    ('M312', 'Conception assistée par ordinateur',           'GM', 3, 20);

-- Un utilisateur dédié, qui ne peut que lire et écrire dans cette base
CREATE USER IF NOT EXISTS 'inscript'@'localhost' IDENTIFIED BY 'inscript2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON inscript_ensa.* TO 'inscript'@'localhost';
FLUSH PRIVILEGES;
```

`SET NAMES utf8mb4` garantit que les accents sont enregistrés correctement (« avancés » et non « avancÃ©s »).
L'utilisateur `inscript` ne peut ni créer ni supprimer de table : si l'application était compromise, l'attaquant
n'aurait que ces droits-là (principe du moindre privilège).

Les droits obtenus :

```
GRANT USAGE ON *.* TO `inscript`@`localhost` IDENTIFIED BY PASSWORD '*33F5…'
GRANT SELECT, INSERT, UPDATE, DELETE ON `inscript_ensa`.* TO `inscript`@`localhost`
```

Les trois bibliothèques, dans `src/main/webapp/WEB-INF/lib` :

| Fichier | Rôle |
|---|---|
| `jakarta.servlet.jsp.jstl-api-3.0.0.jar` | l'API de la JSTL (les balises `c:`) |
| `jakarta.servlet.jsp.jstl-3.0.1.jar` | son implémentation |
| `mysql-connector-j-8.3.0.jar` | le pilote JDBC de MySQL |

### Résultat — point de contrôle

phpMyAdmin montre six lignes dans la table `module`, et Eclipse affiche les trois `.jar` sous
*Java Resources → Libraries → Web App Libraries*.

![Table module dans phpMyAdmin](captures/tp2/01_phpmyadmin_table_module.png)

---

## Étape 2 — Le DAO des modules

### Ce qui est demandé

Le DAO (*Data Access Object*) est la seule classe qui connaît SQL. Les servlets ne connaissent que son
interface : au TP 3, on changera d'implémentation sans toucher aux servlets.

### Réalisation

#### [`DaoException`](../src/main/java/ma/ensaf/inscript/dao/DaoException.java)

Une exception **non vérifiée** : une servlet n'a pas à connaître `SQLException`, ni à la déclarer. La cause
d'origine est conservée pour le diagnostic.

```java
public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

#### L'interface [`ModuleDao`](../src/main/java/ma/ensaf/inscript/dao/ModuleDao.java)

```java
public interface ModuleDao {
    List<Module> findAll();                       // triés par filière, semestre, code
    List<Module> findByFiliere(String filiere);   // triés par semestre, code
    Module findByCode(String code);               // null si le module n'existe pas
    void save(Module module);                     // INSERT
    void delete(String code);                     // DELETE
    boolean prendrePlace(String code);            // retire une place s'il en reste
}
```

#### L'implémentation [`ModuleDaoJdbc`](../src/main/java/ma/ensaf/inscript/dao/ModuleDaoJdbc.java)

Le constructeur reçoit l'URL de la base, l'utilisateur et le mot de passe. Chaque méthode suit le même modèle :
une connexion, un `PreparedStatement` dont les `?` sont remplis par `setString` / `setInt`, un `ResultSet` lu
ligne par ligne, tous ouverts dans un **try-with-resources** (fermés même en cas d'exception), et la
`SQLException` traduite en `DaoException`.

```java
public class ModuleDaoJdbc implements ModuleDao {

    private static final String COLONNES = "SELECT code, intitule, filiere, semestre, places FROM module";

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public ModuleDaoJdbc(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
    }

    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    /** Une ligne du ResultSet devient un Module. */
    private static Module lire(ResultSet rs) throws SQLException {
        return new Module(rs.getString("code"), rs.getString("intitule"), rs.getString("filiere"),
                rs.getInt("semestre"), rs.getInt("places"));
    }

    @Override
    public List<Module> findByFiliere(String filiere) {
        String sql = COLONNES + " WHERE filiere = ? ORDER BY semestre, code";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, filiere);                       // jamais de concaténation
            try (ResultSet rs = ps.executeQuery()) {
                List<Module> modules = new ArrayList<>();
                while (rs.next()) {
                    modules.add(lire(rs));                  // une ligne -> un Module
                }
                return modules;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des modules impossible : " + filiere, e);
        }
    }

    @Override
    public Module findByCode(String code) {
        String sql = COLONNES + " WHERE code = ?";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;         // null si le module n'existe pas
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture du module impossible : " + code, e);
        }
    }

    @Override
    public void save(Module module) {
        String sql = "INSERT INTO module (code, intitule, filiere, semestre, places) VALUES (?, ?, ?, ?, ?)";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, module.getCode());
            ps.setString(2, module.getIntitule());
            ps.setString(3, module.getFiliere());
            ps.setInt(4, module.getSemestre());
            ps.setInt(5, module.getPlaces());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Création du module impossible : " + module.getCode(), e);
        }
    }
    // findAll() (ORDER BY filiere, semestre, code) et delete() suivent le même modèle.
```

**`prendrePlace` vérifie et retire la place dans la même instruction SQL.** La base exécute un `UPDATE` sur une
ligne de façon atomique : la ligne est verrouillée pendant la mise à jour, donc deux appels simultanés ne peuvent
pas prendre la même dernière place.

```java
    @Override
    public boolean prendrePlace(String code) {
        String sql = "UPDATE module SET places = places - 1 WHERE code = ? AND places > 0";
        try (Connection cx = connexion();
             PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, code);
            return ps.executeUpdate() == 1;   // 1 ligne modifiée : place prise ; 0 : complet (ou inconnu)
        } catch (SQLException e) {
            throw new DaoException("Prise de place impossible : " + code, e);
        }
    }
}
```

#### L'essai sans Tomcat : [`EssaiDao`](../src/main/java/ma/ensaf/inscript/outils/EssaiDao.java)

Une classe avec un `main`, lancée par *Run As → Java Application*. Un argument facultatif permet d'essayer un
mot de passe faux.

```java
public class EssaiDao {

    private static final String URL = "jdbc:mysql://localhost:3306/inscript_ensa";
    private static final String UTILISATEUR = "inscript";

    public static void main(String[] args) {
        String motDePasse = args.length > 0 ? args[0] : "inscript2026";
        ModuleDao dao = new ModuleDaoJdbc(URL, UTILISATEUR, motDePasse);
        try {
            System.out.println("findByFiliere(\"GI\") :");
            for (Module m : dao.findByFiliere("GI")) {
                System.out.println("  " + texte(m));
            }
            System.out.println("findByCode(\"M233\") : " + texte(dao.findByCode("M233")));
            System.out.println("findByCode(\"Z999\") : " + texte(dao.findByCode("Z999")));
            // ... (expérience d'injection, étape 6)
        } catch (DaoException e) {
            System.out.println("DaoException : " + e.getMessage());
            System.out.println("  cause : " + e.getCause());
        }
    }
}
```

### Résultat — point de contrôle

Avec le bon mot de passe, les quatre modules GI dans l'ordre M231, M232, M233, M241, puis M233 avec 0 place,
puis `null` :

```
findByFiliere("GI") :
  M231 | Technologie Jakarta EE et frameworks avancés | GI | S3 | 40 place(s)
  M232 | Bases de données avancées et NoSQL | GI | S3 | 35 place(s)
  M233 | Réseaux et sécurité | GI | S3 | 0 place(s)
  M241 | Intelligence artificielle | GI | S4 | 30 place(s)
findByCode("M233") : M233 | Réseaux et sécurité | GI | S3 | 0 place(s)
findByCode("Z999") : null
```

Avec un mot de passe faux, une `DaoException` dont la cause est *Access denied for user 'inscript'* :

```
findByFiliere("GI") :
DaoException : Lecture des modules impossible : GI
  cause : java.sql.SQLException: Access denied for user 'inscript'@'localhost' (using password: YES)
```

---

## Étape 3 — Le DAO dans l'application

### Ce qui est demandé

Lire la connexion dans `web.xml`, créer un seul DAO au démarrage, et faire passer `Donnees` par lui. Dans
`inscrire()`, la place se prend par le DAO, et le bloc `synchronized` du TP 1 est retiré.

### Réalisation

#### La connexion dans [`web.xml`](../src/main/webapp/WEB-INF/web.xml), pas dans le code

```xml
<context-param>
    <param-name>db.url</param-name>
    <param-value>jdbc:mysql://localhost:3306/inscript_ensa</param-value>
</context-param>
<context-param>
    <param-name>db.utilisateur</param-name>
    <param-value>inscript</param-value>
</context-param>
<context-param>
    <param-name>db.motDePasse</param-name>
    <param-value>inscript2026</param-value>
</context-param>

<!-- Les formulaires envoient de l'UTF-8 : les accents saisis arrivent intacts en base -->
<request-character-encoding>UTF-8</request-character-encoding>
<response-character-encoding>UTF-8</response-character-encoding>
```

#### [`DemarrageListener`](../src/main/java/ma/ensaf/inscript/web/DemarrageListener.java)

Il charge le pilote, crée **un seul** `ModuleDaoJdbc` pour toute l'application, le range dans le contexte sous le
nom `moduleDao`, et le passe au constructeur de `Donnees`.

```java
@Override
public void contextInitialized(ServletContextEvent sce) {
    ServletContext ctx = sce.getServletContext();

    // Sous Tomcat, le gestionnaire de pilotes est initialisé avant le chargement des .jar
    // de WEB-INF/lib : il faut lui désigner le pilote, une fois, au démarrage.
    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
    } catch (ClassNotFoundException e) {
        throw new IllegalStateException("Pilote JDBC introuvable dans WEB-INF/lib", e);
    }

    ModuleDao moduleDao = new ModuleDaoJdbc(
            ctx.getInitParameter("db.url"),
            ctx.getInitParameter("db.utilisateur"),
            ctx.getInitParameter("db.motDePasse"));
    ctx.setAttribute("moduleDao", moduleDao);

    Donnees donnees = new Donnees(moduleDao);
    // ... lecture de delaiVerificationMs, comme au TP 1
    ctx.setAttribute("donnees", donnees);

    ctx.log(">>> Inscript'ENSA demarree : " + moduleDao.findAll().size()
            + " modules dans MySQL (delaiVerificationMs = " + delai + ")");
}
```

Les messages de démarrage et d'arrêt passent par `ServletContext.log()`, le journal du conteneur, qui s'affiche
dans la console d'Eclipse.

![Démarrage : 6 modules lus dans MySQL](captures/tp2/70_console_demarrage_mysql.png)

#### [`Donnees`](../src/main/java/ma/ensaf/inscript/model/Donnees.java)

Les modules ne sont plus en mémoire : `modules()`, `modulesDe()`, `module()` et `ajouterModule()` appellent le
DAO. Les étudiants et les inscriptions restent en mémoire ; comme `inscrire()` n'est plus `synchronized`, les
inscriptions sont rangées dans des collections sûres en concurrence (`ConcurrentHashMap`,
`CopyOnWriteArrayList`).

```java
private final ModuleDao moduleDao;
private final Map<String, List<Module>> inscriptions = new ConcurrentHashMap<>();

public Donnees(ModuleDao moduleDao) {
    this.moduleDao = moduleDao;
    // les quatre étudiants de départ, toujours en mémoire
}

public List<Module> modules()                 { return moduleDao.findAll(); }
public List<Module> modulesDe(String filiere) { return moduleDao.findByFiliere(filiere); }
public Module module(String code)             { return moduleDao.findByCode(code); }
public void ajouterModule(Module m)           { moduleDao.save(m); }
```

Dans `inscrire()`, après les contrôles de R1 et R2 et le délai simulé, **la place se prend par le DAO** :

```java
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
```

### Résultat — point de contrôle

La version 1 fonctionne comme avant, mais sur les données de MySQL. Dans la base, nous passons les places de M232
à 7 ; `/modules` rechargé affiche **7**.

| M232 à 7 places dans phpMyAdmin | `/modules` affiche 7 |
|---|---|
| ![](captures/tp2/12_phpmyadmin_M232_7.png) | ![](captures/tp2/13_catalogue_M232_7.png) |

La valeur a ensuite été remise à 35.

---

## Étape 4 — Les vues JSP

### Ce qui est demandé

Chaque servlet suit maintenant le même schéma : lire la requête, appeler le DAO ou `Donnees`, déposer des
attributs de requête, puis faire un `forward` vers une vue de `WEB-INF/vues`. Plus aucun `out.println` dans les
servlets ; les vues utilisent la JSTL et l'EL, jamais de code Java, et toute donnée s'affiche avec `<c:out>`.

### Réalisation

#### Une servlet contrôleur : [`ModulesServlet`](../src/main/java/ma/ensaf/inscript/web/ModulesServlet.java)

Le traitement de la filière et du cookie est celui du TP 1 ; la fin de chaque méthode est désormais un forward :

```java
private void afficherListe(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {

    Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
    ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
    String filiere = req.getParameter("filiere");
    // ... validation de la filière (404 si inconnue) et cookie derniereFiliere, comme au TP 1

    // MVC : la servlet prépare les données, la vue les affiche
    req.setAttribute("titre", (filiere != null) ? "Catalogue des modules " + filiere : "Catalogue des modules");
    req.setAttribute("filiere", filiere);
    req.setAttribute("modules", (filiere != null) ? moduleDao.findByFiliere(filiere) : moduleDao.findAll());
    req.getRequestDispatcher("/WEB-INF/vues/modules.jsp").forward(req, resp);
}

private void afficherDetail(HttpServletRequest req, HttpServletResponse resp, String code)
        throws ServletException, IOException {

    ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
    Module m = moduleDao.findByCode(code);
    if (m == null) {
        resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
        return;
    }
    req.setAttribute("titre", m.getCode() + " - " + m.getIntitule());
    req.setAttribute("module", m);
    req.getRequestDispatcher("/WEB-INF/vues/module.jsp").forward(req, resp);
}
```

#### L'en-tête et le pied : [`entete.jspf`](../src/main/webapp/WEB-INF/vues/entete.jspf) et [`pied.jspf`](../src/main/webapp/WEB-INF/vues/pied.jspf)

Ils remplacent `EnteteServlet`, `PiedServlet` et `Page`, supprimés. Chaque vue les inclut par
`<%@ include file="entete.jspf" %>` en tête et `<%@ include file="pied.jspf" %>` en fin. L'en-tête lit l'état de
connexion dans `${sessionScope.cne}` et `${sessionScope.role}` :

```jsp
<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="UTF-8">
<title><c:out value="${titre}"/> - Inscript'ENSA</title>
</head>
<body>
<nav>
  <a href="<c:url value='/modules'/>">Catalogue</a> |
  <form action="<c:url value='/recherche'/>" method="get" style="display:inline;">
    <input type="text" name="q" placeholder="Code ou intitulé">
    <input type="submit" value="Rechercher">
  </form> |
  <c:choose>
    <c:when test="${not empty sessionScope.cne}">
      <a href="<c:url value='/etudiant/dossier'/>">Mon dossier</a> |
      <a href="<c:url value='/etudiant/panier'/>">Mon panier</a> |
      <form action="<c:url value='/deconnexion'/>" method="post" style="display:inline;">
        <input type="submit" value="Déconnexion (<c:out value='${sessionScope.cne}'/>)">
      </form>
    </c:when>
    <c:when test="${sessionScope.role == 'admin'}">
      <a href="<c:url value='/admin/inscrits'/>">Administration</a> |
      <a href="<c:url value='/admin/modules/nouveau'/>">Nouveau module</a> |
      <form action="<c:url value='/deconnexion'/>" method="post" style="display:inline;">
        <input type="submit" value="Déconnexion (admin)">
      </form>
    </c:when>
    <c:otherwise>
      <a href="<c:url value='/connexion'/>">Connexion</a>
    </c:otherwise>
  </c:choose>
</nav>
<h1><c:out value="${titre}"/></h1>
```

Le pied affiche `${initParam.anneeUniversitaire}` et la ligne de contrôle. Comme la vue est atteinte par un
forward, l'URL demandée par le navigateur se lit dans les attributs `jakarta.servlet.forward.*` (question Q2) :

```jsp
<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<hr>
<footer>
  <p>ENSA Fès, année universitaire <c:out value="${initParam.anneeUniversitaire}"/></p>
  <p><code><c:out value="${pageContext.request.method}"/>
    URL demandée = <c:out value="${requestScope['jakarta.servlet.forward.request_uri']}"/>
    | servletPath = <c:out value="${requestScope['jakarta.servlet.forward.servlet_path']}"/>
    | pathInfo = <c:out value="${requestScope['jakarta.servlet.forward.path_info']}" default="null"/>
    | queryString = <c:out value="${requestScope['jakarta.servlet.forward.query_string']}" default="null"/></code></p>
  <p><code>requestURI = <c:out value="${pageContext.request.requestURI}"/></code></p>
</footer>
</body>
</html>
```

#### Une vue par page

| Servlet | Vue | Attributs principaux |
|---|---|---|
| `ModulesServlet` | `modules.jsp`, `module.jsp` | `modules`, `filiere`, `message` ; `module` |
| `RechercheServlet` | `resultats.jsp` | `modules`, `q` |
| `ConnexionServlet` | `connexion.jsp` | `erreur` |
| `DossierServlet` | `dossier.jsp` | `etudiant`, `inscriptions`, `flash`, `connectes` |
| `PanierServlet` | `panier.jsp` | `modules` (ceux du panier) |
| `InscritsServlet` | `inscrits.jsp` | `lignes` (module, inscrits) ou `inscrits` |
| `NouveauModuleServlet` | `formulaire-module.jsp` | `erreurs` (une `Map` champ → message) |

Le cœur de [`modules.jsp`](../src/main/webapp/WEB-INF/vues/modules.jsp) : `c:forEach` parcourt la liste,
`c:url` construit les liens (avec le contexte `/inscript`), `c:choose` affiche « complet » ou le nombre de places,
`c:out` échappe chaque donnée.

```jsp
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty message}">
  <p style="color:red; font-weight:bold;"><c:out value="${message}"/></p>
</c:if>

<table border="1">
  <tr><th>Code</th><th>Intitulé</th><th>Filière</th><th>Semestre</th><th>Places</th></tr>
  <c:forEach var="m" items="${modules}">
    <tr>
      <td><a href="<c:url value='/modules/${m.code}'/>"><c:out value="${m.code}"/></a></td>
      <td><c:out value="${m.intitule}"/></td>
      <td><c:out value="${m.filiere}"/></td>
      <td>S${m.semestre}</td>
      <td><c:choose>
            <c:when test="${m.complet}">complet</c:when>
            <c:otherwise>${m.places}</c:otherwise>
          </c:choose></td>
    </tr>
  </c:forEach>
</table>

<%@ include file="pied.jspf" %>
```

`${m.complet}` appelle `isComplet()` de `Module` : l'EL lit les propriétés d'un JavaBean par ses getters.

Dans [`module.jsp`](../src/main/webapp/WEB-INF/vues/module.jsp), le bouton d'ajout au panier n'apparaît que pour
un étudiant connecté et un module non complet :

```jsp
<c:if test="${not empty sessionScope.cne and not module.complet}">
  <form action="<c:url value='/etudiant/panier'/>" method="post">
    <input type="hidden" name="action" value="ajouter">
    <input type="hidden" name="code" value="<c:out value='${module.code}'/>">
    <input type="submit" value="Ajouter à mon panier">
  </form>
</c:if>
```

Le dossier reçoit le message flash par la requête : `DossierServlet` le lit dans la session, l'efface, puis le
dépose comme attribut de requête pour la vue.

```java
Object flash = session.getAttribute("flash");
session.removeAttribute("flash");
...
req.setAttribute("flash", flash);
req.getRequestDispatcher("/WEB-INF/vues/dossier.jsp").forward(req, resp);
```

### Résultat — point de contrôle

Toutes les pages s'affichent comme en version 1 :

| Catalogue `/modules` | Catalogue GI | Fiche de M231 |
|---|---|---|
| ![](captures/tp2/02_catalogue.png) | ![](captures/tp2/03_catalogue_GI.png) | ![](captures/tp2/04_detail_M231.png) |

| Recherche `jakarta` (forward) | Recherche `M23` (plusieurs) | Recherche `xyz` (message) |
|---|---|---|
| ![](captures/tp2/05_recherche_jakarta.png) | ![](captures/tp2/06_recherche_M23.png) | ![](captures/tp2/07_recherche_xyz.png) |

| Connexion ratée | Module inconnu → 404 | Administration en anonyme → 403 |
|---|---|---|
| ![](captures/tp2/11_connexion_ratee.png) | ![](captures/tp2/09_module_inconnu_404.png) | ![](captures/tp2/10_admin_anonyme_403.png) |

`/inscript/WEB-INF/vues/modules.jsp` tapé dans le navigateur répond **404** : le conteneur ne sert jamais
directement le contenu de `WEB-INF`.

![Une vue ouverte directement : 404](captures/tp2/08_vue_directe_404.png)

Une recherche de `out.println` dans `src/main/java` ne trouve plus rien dans le paquetage `web`.

**La session, le panier, les filtres et les listeners de la version 1 fonctionnent toujours.** Salma met M231,
M233 et M311 dans son panier et valide : M233 est refusé par la base (`prendrePlace` renvoie `false`), M311 par
R1.

| Panier de Salma | Dossier après la validation |
|---|---|
| ![](captures/tp2/30_panier_salma.png) | ![](captures/tp2/31_dossier_flash.png) |

---

## Étape 5 — Créer et supprimer des modules

### Ce qui est demandé

La création garde les cinq contrôles du TP 1 (l'unicité du code se vérifie avec `findByCode`), réaffiche les
valeurs saisies et un message sous chaque champ, puis `save` et redirection. La suppression se fait par un
formulaire POST, et un module qui a des inscrits ne se supprime pas.

### Réalisation

#### Création : [`NouveauModuleServlet`](../src/main/java/ma/ensaf/inscript/web/NouveauModuleServlet.java)

```java
Map<String, String> erreurs = new HashMap<>();    // champ -> message

String code = champ(req, "code");
if (!code.matches("[A-Z][0-9]{3}")) {
    erreurs.put("code", "Une lettre majuscule et trois chiffres (ex. M231)");
} else if (moduleDao.findByCode(code) != null) {   // unicité vérifiée dans la base
    erreurs.put("code", "Le module " + code + " existe déjà");
}
String intitule = champ(req, "intitule");
if (intitule.isEmpty()) {
    erreurs.put("intitule", "L'intitulé est obligatoire");
}
String filiere = champ(req, "filiere");
if (!donnees.filiereExiste(filiere)) {
    erreurs.put("filiere", "GI ou GM");
}
int semestre = entier(champ(req, "semestre"));
if (semestre < 1 || semestre > 10) {
    erreurs.put("semestre", "Un nombre de 1 à 10");
}
int places = entier(champ(req, "places"));
if (places < 0) {
    erreurs.put("places", "Un nombre positif ou nul");
}

if (!erreurs.isEmpty()) {
    req.setAttribute("titre", "Nouveau module");
    req.setAttribute("erreurs", erreurs);
    req.getRequestDispatcher("/WEB-INF/vues/formulaire-module.jsp").forward(req, resp);
    return;
}
moduleDao.save(new Module(code, intitule, filiere, semestre, places));
resp.sendRedirect(req.getContextPath() + "/modules/" + code);
```

Dans [`formulaire-module.jsp`](../src/main/webapp/WEB-INF/vues/formulaire-module.jsp), chaque champ reprend la
valeur saisie (`${param.code}`) et affiche son message (`${erreurs.code}`) ; l'EL lit une `Map` par sa clé :

```jsp
<c:if test="${not empty erreurs}">
  <p style="color:red;">Le formulaire contient ${erreurs.size()} erreur(s).</p>
</c:if>
<form action="<c:url value='/admin/modules/nouveau'/>" method="post">
  <p><label>Code : <input type="text" name="code" value="<c:out value='${param.code}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.code}"/></span></p>
  <p><label>Intitulé : <input type="text" name="intitule" value="<c:out value='${param.intitule}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.intitule}"/></span></p>
  <%-- filiere, semestre et places sur le même modèle --%>
  <p><input type="submit" value="Créer"></p>
</form>
```

#### Suppression : [`SupprimerModuleServlet`](../src/main/java/ma/ensaf/inscript/web/SupprimerModuleServlet.java)

Sur `/admin/inscrits`, un bouton **Supprimer** par module : un formulaire POST avec le code en champ caché.

```jsp
<td><form action="<c:url value='/admin/modules/supprimer'/>" method="post" style="display:inline;">
      <input type="hidden" name="code" value="<c:out value='${l.module.code}'/>">
      <input type="submit" value="Supprimer">
    </form></td>
```

La servlet est sous `/admin/*`, donc protégée par AdminFilter (R5). Elle n'accepte que POST, car elle modifie
les données, et se termine toujours par une redirection avec un message flash :

```java
@WebServlet("/admin/modules/supprimer")
public class SupprimerModuleServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        ModuleDao moduleDao = (ModuleDao) getServletContext().getAttribute("moduleDao");
        String code = req.getParameter("code");

        String flash;
        if (code == null || moduleDao.findByCode(code) == null) {
            flash = "Module inconnu : " + code;
        } else if (!donnees.inscritsA(code).isEmpty()) {
            flash = code + " a des inscrits : suppression refusée";   // un module qui a des inscrits reste
        } else {
            moduleDao.delete(code);
            flash = code + " supprimé";
        }
        req.getSession().setAttribute("flash", flash);
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
    }
}
```

### Résultat — point de contrôle

| Formulaire avec cinq erreurs, valeurs conservées | Code déjà existant (M231) |
|---|---|
| ![](captures/tp2/21_formulaire_5_erreurs.png) | ![](captures/tp2/22_formulaire_code_existant.png) |

Nous créons M299 « Test de charge », GI, semestre 3, 1 place : redirection vers sa fiche, et **il apparaît dans
phpMyAdmin**.

| M299 créé | M299 dans phpMyAdmin |
|---|---|
| ![](captures/tp2/23_M299_cree.png) | ![](captures/tp2/24_phpmyadmin_M299.png) |

Suppression : M299 est supprimé ; la suppression de M231, où Salma est inscrite, est refusée.

| M299 supprimé | « M231 a des inscrits : suppression refusée » |
|---|---|
| ![](captures/tp2/26_M299_supprime.png) | ![](captures/tp2/33_suppression_refusee_M231.png) |

M299 a ensuite été recréé pour l'étape 6. **Après l'arrêt et le redémarrage de Tomcat, il est toujours dans le
catalogue** : la console annonce les modules lus dans MySQL, M299 compris.

| Console après le redémarrage | Catalogue après le redémarrage |
|---|---|
| ![](captures/tp2/71_console_redemarrage_10_modules.png) | ![](captures/tp2/60_catalogue_apres_redemarrage.png) |

---

## Étape 6 — La dernière place et l'injection SQL

### La dernière place

`delaiVerificationMs` est mis à **200** dans `web.xml`, Tomcat redémarré, puis `outils.Rafale` est lancé sur
M299 (1 place). Comme au TP 1, le programme connecte Salma, Youssef et Hajar, met le module dans chaque panier et
envoie les trois validations en même temps. Pour enchaîner les essais sans redémarrer Tomcat entre deux (les
inscriptions sont en mémoire et R2 refuserait un deuxième essai sur le même module), chaque essai utilise un
module neuf à 1 place.

| Délai | `synchronized` | Essai | Module | Places restantes | Inscrits |
|---|---|---|---|---|---|
| 200 ms | non | 1 | M299 | 0 | 1 |
| 200 ms | non | 2 | M298 | 0 | 1 |
| 200 ms | non | 3 | M297 | 0 | 1 |

Rappel du TP 1, dans les mêmes conditions mais sans base : **3 inscrits pour 1 place, et −2 places**.

Un essai de contrôle mesure le chevauchement et lit le message reçu par chaque étudiant : les trois validations
partent à moins de 13 ms d'écart et durent chacune environ 260 ms (le délai de 200 ms compris), donc elles se
déroulent bien en même temps. Une seule est acceptée, les deux autres reçoivent « est complet » :

```
D130000103 départ 1 ms,  fin 263 ms : 0 inscription(s) validée(s). Refusées : M296 est complet
D130000101 départ 1 ms,  fin 266 ms : 1 inscription(s) validée(s).
D130000104 départ 13 ms, fin 268 ms : 0 inscription(s) validée(s). Refusées : M296 est complet
```

| M299 après la rafale : 1 inscrit, 0 place | La table après les rafales |
|---|---|
| ![](captures/tp2/50_rafale_M299_1_inscrit_0_place.png) | ![](captures/tp2/52_phpmyadmin_apres_rafales.png) |

Les trois threads passent le délai ensemble, puis envoient chacun leur `UPDATE ... WHERE code = ? AND places > 0`.
MySQL les exécute l'un après l'autre sur la ligne verrouillée : le premier trouve `places = 1` et modifie une
ligne ; les deux suivants trouvent `places = 0`, la condition est fausse, aucune ligne n'est modifiée, et
`prendrePlace` renvoie `false`. Le délai a été remis à 0 ensuite.

### L'injection SQL

Dans `EssaiDao`, nous appelons `findByFiliere("GI' OR '1'='1")`, puis une méthode **volontairement fautive**,
écrite seulement dans `EssaiDao`, qui construit la même requête par concaténation avec un `Statement` :

```java
/** VOLONTAIREMENT FAUTIVE, pour l'expérience seulement. Ne jamais mettre ce code dans l'application. */
private static List<Module> findByFiliereConcatene(String motDePasse, String filiere) {
    String sql = "SELECT code, intitule, filiere, semestre, places FROM module"
            + " WHERE filiere = '" + filiere + "'";
    try (Connection cx = DriverManager.getConnection(URL, UTILISATEUR, motDePasse);
         Statement st = cx.createStatement();
         ResultSet rs = st.executeQuery(sql)) {
        ...
    }
}
```

Résultat :

```
PreparedStatement, findByFiliere("GI' OR '1'='1") : 0 module(s)
Statement concaténé, avec "GI' OR '1'='1" : 6 module(s)
  M231 | Technologie Jakarta EE et frameworks avancés | GI | S3 | 40 place(s)
  M232 | Bases de données avancées et NoSQL | GI | S3 | 35 place(s)
  M233 | Réseaux et sécurité | GI | S3 | 0 place(s)
  M241 | Intelligence artificielle | GI | S4 | 30 place(s)
  M311 | Mécanique des fluides | GM | S3 | 25 place(s)
  M312 | Conception assistée par ordinateur | GM | S3 | 20 place(s)
```

### Résultat — point de contrôle

À 200 ms et sans `synchronized`, le module finit à chaque essai avec **1 inscrit et 0 place** : les deux autres
validations ont été refusées (« est complet »). Le `PreparedStatement` ne renvoie **aucun** module pour
`GI' OR '1'='1` ; la version concaténée les renvoie **tous**.

---

## Questions

**Q1 — Qu'est-ce qui reste dans une servlet, qu'est-ce qui part dans la vue ? Pourquoi ranger les vues dans `WEB-INF` ?**

La **servlet** garde le rôle de contrôleur : lire et valider les paramètres, contrôler l'accès, appeler le DAO ou
`Donnees`, choisir la réponse (un forward vers une vue, une redirection, une erreur 404) et déposer les données
dans des attributs de requête. La **vue** ne fait qu'afficher ces attributs en HTML, avec l'EL et la JSTL, sans
code Java ni accès aux données. Les vues sont rangées dans `WEB-INF` parce que le conteneur ne sert jamais
directement ce dossier : `/inscript/WEB-INF/vues/modules.jsp` répond 404. Une vue ne peut donc être atteinte
que par sa servlet, qui a préparé ses attributs et fait les contrôles ; ouverte seule, elle s'afficherait vide
ou contournerait la logique et la sécurité du contrôleur.

**Q2 — Le pied affiche maintenant `/inscript/WEB-INF/vues/modules.jsp` comme URI de la requête, et non `/inscript/modules`. Pourquoi ? Comment afficher l'URL demandée par le navigateur ?**

Parce que la page est produite après un **forward** de `ModulesServlet` vers la JSP. Pendant un forward, le
conteneur met à jour le chemin de la requête pour qu'il désigne la ressource cible : `getRequestURI()` donne donc
l'URI de la vue. C'est l'inverse de l'include du TP 1, où les méthodes de la requête continuaient de désigner la
page d'origine. L'URL demandée par le navigateur est conservée par le conteneur dans l'attribut
`jakarta.servlet.forward.request_uri` (avec `forward.servlet_path`, `forward.path_info` et
`forward.query_string`), comme nous l'avions vu à la situation 2 du TP 1 (E1). Notre pied affiche les deux :

```
GET URL demandée = /inscript/modules | servletPath = /modules | pathInfo = null | queryString = filiere=GI
requestURI = /inscript/WEB-INF/vues/modules.jsp
```

**Q3 — Créez un module dont l'intitulé est `<i>Test</i>`. Affichez-le une fois avec `${m.intitule}`, une fois avec `<c:out>`. Que voit-on, et quel risque l'EL seule fait-elle courir ?**

Nous avons créé le module X001 avec cet intitulé et l'avons affiché des deux façons sur sa fiche (lignes
ajoutées temporairement à `module.jsp`, puis retirées, et le module supprimé). Le HTML reçu par le navigateur :

```html
<p>EXP-Q3 avec l'EL seule : <i>Test</i></p>
<p>EXP-Q3 avec c:out : &lt;i&gt;Test&lt;/i&gt;</p>
```

![L'EL seule et c:out](captures/tp2/40_Q3_EL_seule_et_c_out.png)

Avec l'EL seule, la balise est **interprétée** : « Test » s'affiche en italique. Avec `<c:out>`, les caractères
`<` et `>` sont échappés et l'intitulé s'affiche tel qu'il a été saisi. L'EL seule n'échappe rien : une donnée
venue d'un utilisateur ou de la base est insérée telle quelle dans la page. À la place de `<i>`, un attaquant
pourrait enregistrer un `<script>` qui s'exécuterait dans le navigateur de chaque visiteur du catalogue
(**faille XSS stockée**) : vol du cookie de session, actions faites au nom de l'administrateur. C'est pourquoi
toute donnée s'affiche avec `<c:out>`.

**Q4 — Ouvrez `/modules` dans une fenêtre privée : un cookie JSESSIONID apparaît-il, alors qu'il n'apparaissait pas en version 1 ? Pourquoi ?**

**Oui.** Dans une fenêtre privée neuve, après le seul chargement de `/modules`, le navigateur a reçu un cookie
`JSESSIONID` (HttpOnly). En version 1, aucune page publique ne créait de session, car l'en-tête utilisait
`getSession(false)`. La cause est la **directive `page`** : son attribut `session` vaut `true` par défaut, et
chaque JSP qui ne précise rien obtient l'objet implicite `session`, donc le code généré par Jasper appelle
`request.getSession()`, qui **crée** une session si elle n'existe pas. Pour un client sans cookie (un robot, par
exemple), on voit même `c:url` réécrire les liens avec `;jsessionid=...` pour suivre cette session. On retrouve le
problème de Q3.4 du TP 1 : des sessions créées pour chaque visiteur anonyme. Le remède est
`<%@ page session="false" %>` dans les vues qui n'ont pas besoin de la session. L'en-tête lit
`${sessionScope.cne}`, qui ne voit plus la session quand l'attribut vaut `false` : il faudrait alors lire l'état
de connexion autrement, par exemple dans un attribut de requête déposé par le contrôleur.

**Q5 — Les résultats de l'expérience d'injection, et pourquoi le `PreparedStatement` protège.**

Avec la valeur `GI' OR '1'='1` :

| Méthode | Requête réellement exécutée | Résultat |
|---|---|---|
| `Statement` + concaténation | `... WHERE filiere = 'GI' OR '1'='1'` | **6 modules** : la condition est toujours vraie |
| `PreparedStatement` | `... WHERE filiere = ?` avec la valeur `GI' OR '1'='1` | **0 module** : aucune filière ne porte ce nom |

Avec la concaténation, l'apostrophe de la valeur ferme la chaîne SQL : la donnée de l'utilisateur **devient du
code SQL**. Avec le `PreparedStatement`, la requête est envoyée et analysée **avant** les valeurs, avec des `?` à
leur place ; la valeur voyage séparément et n'est jamais interprétée comme du SQL, même si elle contient des
apostrophes ou des mots-clés. Sur une page de connexion, la même technique permettrait d'entrer sans mot de
passe ; avec un `PreparedStatement`, elle échoue.

**Q6 — Pourquoi `prendrePlace` protège-t-il la dernière place sans `synchronized` ? La protection tiendrait-elle avec deux Tomcat devant la même base ?**

Parce que le test et la modification sont faits **dans une seule instruction SQL**, exécutée par la base de
façon atomique : `UPDATE module SET places = places - 1 WHERE code = ? AND places > 0`. Pendant cet `UPDATE`,
MySQL (InnoDB) verrouille la ligne : un deuxième `UPDATE` sur la même ligne attend la fin du premier, puis
réévalue la condition `places > 0` sur la valeur à jour. Il n'existe plus d'intervalle entre « il reste une
place » et « je la retire » où un autre thread pourrait se glisser, et `executeUpdate()` dit si la place a été
prise (1 ligne) ou non (0). **Oui, la protection tient avec deux Tomcat** : le verrou est posé par la base, que
les deux serveurs partagent, alors que `synchronized` n'existe que dans une JVM (Q5.4 du TP 1).

**Q7 — Faites une inscription, puis redémarrez Tomcat. Que deviennent les places du module, et l'inscription ? Quelle incohérence apparaît ?**

Salma s'est inscrite à M231 : la base est passée de 40 à **39** places, et `/admin/inscrits?code=M231` affichait
1 inscrit. Après le redémarrage de Tomcat, M231 a toujours **39 places** (la base les a gardées), mais
**0 inscrit** : l'inscription était en mémoire, dans `Donnees`, et a disparu.

![M231 après le redémarrage : 0 inscrit, 39 places](captures/tp2/61_Q7_M231_apres_redemarrage.png)

L'incohérence : une place est occupée par une inscription qui n'existe plus. La somme « inscrits + places
restantes » ne vaut plus la capacité du module, Salma n'apparaît plus dans aucune liste d'inscrits, et elle peut
se réinscrire et prendre une **deuxième** place. Les deux informations liées (la place et l'inscription) sont
rangées dans deux endroits qui n'ont pas la même durée de vie. Il faudrait mettre aussi les inscriptions dans la
base (tables `etudiant` et `inscription`, l'extension de ce TP).

**Q8 — À préparer pour le TP 3. Dans `inscrire`, que se passe-t-il si `prendrePlace` réussit et que l'enregistrement de l'inscription échoue juste après ? Quelle garantie manque ?**

La place est déjà retirée dans la base (l'`UPDATE` est validé immédiatement, en mode *auto-commit*), mais
l'inscription n'est pas enregistrée : une place est **perdue**, sans aucun inscrit en face, et l'étudiant reçoit
une erreur. C'est la même incohérence qu'en Q7. Il manque l'**atomicité** : les deux opérations, retirer la place
et enregistrer l'inscription, doivent réussir ensemble ou échouer ensemble. C'est le rôle d'une **transaction**
(une seule connexion, `setAutoCommit(false)`, puis `commit()` si tout a réussi, `rollback()` sinon), qui sera
gérée par le conteneur au TP 3 avec JPA et les transactions.

---

## Rendu du TP 2

**Obligatoire**

- [x] La base `inscript_ensa` et les trois bibliothèques en place ; la connexion à la base lue dans `web.xml`
- [x] `ModuleDao` et `ModuleDaoJdbc` : `PreparedStatement` partout, try-with-resources, `SQLException` traduite en `DaoException`
- [x] Le DAO créé une seule fois par `DemarrageListener` et rangé dans le contexte
- [x] MVC : chaque servlet fait un forward vers une vue de `WEB-INF/vues` ; aucune vue ne s'ouvre directement ; plus de `out.println` dans `web`
- [x] En-tête et pied en `.jspf` ; toute donnée affichée avec `<c:out>` ; `c:forEach`, `c:choose`, `c:url`
- [x] Création de module contrôlée (valeurs conservées, un message par champ) ; suppression par POST suivi d'une redirection
- [x] La session, le panier, les filtres et les listeners de la version 1 fonctionnent toujours
- [x] La dernière place protégée par `prendrePlace` : la rafale donne 1 inscrit et 0 place
- [x] `reponses/tp2.md`, `LISEZMOI.md` à jour, étiquette `tp2`

---

## Conclusion

La version 2 a les mêmes URL et les mêmes fonctionnalités que la version 1, mais elle est organisée en couches :

- **la présentation** est dans des vues JSP, qui ne contiennent que du HTML, de l'EL et la JSTL ; les servlets
  ne font plus que contrôler. Le code est plus court et chaque fichier n'a plus qu'un rôle ;
- **l'accès aux données** est isolé dans un DAO derrière une interface : c'est la seule classe qui connaît SQL ;
- **la base protège ses propres règles** : un `UPDATE` conditionnel suffit à garder la dernière place, sans
  `synchronized`, et même avec plusieurs serveurs ;
- **les données saisies ne deviennent jamais du code** : `PreparedStatement` contre l'injection SQL, `<c:out>`
  contre le XSS.

Deux limites restent, et nous les avons mesurées (Q7 et Q8) : les inscriptions sont encore en mémoire, et la
prise de place et l'inscription ne sont pas réunies dans une transaction. Le TP 3 répond aux deux avec JPA, CDI
et les transactions.
