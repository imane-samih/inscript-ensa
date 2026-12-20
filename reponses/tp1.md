<div align="center">

# Inscript'ENSA — Compte rendu du TP 1

## Servlets : la version en mémoire

**M231 · Technologie Jakarta EE et frameworks avancés**
École Nationale des Sciences Appliquées de Fès — Université Sidi Mohamed Ben Abdellah
Année universitaire 2026-2027

| Membres du groupe |
|:---:|
| Samih Imane |
| Lakhdim Fatima Zahra |
| Faiz Mohammed |

Enseignant : Nour Eddine Khender · Étiquette Git : `tp1` · Serveur : Apache Tomcat 11

</div>

---

## Table des matières

- [Introduction](#introduction)
- [Mise en place](#mise-en-place)
- [Situation 1 — Une servlet, plusieurs URL](#situation-1--une-servlet-plusieurs-url)
- [Situation 2 — Une servlet dans une servlet](#situation-2--une-servlet-dans-une-servlet)
- [Situation 3 — Se souvenir d'un étudiant](#situation-3--se-souvenir-dun-étudiant)
- [Situation 4 — Les filtres](#situation-4--les-filtres)
- [Situation 5 — Cycle de vie, configuration et concurrence](#situation-5--cycle-de-vie-configuration-et-concurrence)
- [Les URL de la version 1 et questions de synthèse](#les-url-de-la-version-1-et-questions-de-synthèse)
- [Rendu du TP 1](#rendu-du-tp-1)
- [Conclusion](#conclusion)

---

## Introduction

L'objectif de ce TP est de construire la **version 1** d'Inscript'ENSA, la plateforme d'inscription aux modules
de l'ENSA Fès, en n'utilisant que l'API Servlet : servlets, filtres, listeners, sessions et cookies. Toutes les
données vivent en mémoire, dans un objet `Donnees` rangé dans le `ServletContext`, et le HTML est écrit avec
`response.getWriter()`.

À la fin du TP, l'application permet à :

- un **visiteur** de parcourir le catalogue par filière, d'ouvrir la fiche d'un module et de faire une recherche ;
- un **étudiant** de se connecter, de remplir un panier sur plusieurs pages et de le valider, les refus (R1 à R3)
  s'affichant avec leur message ;
- l'**administrateur** de voir les inscrits, de mettre le site en maintenance et de créer des modules.

### Architecture de la version 1

```
                    Tomcat 11 · application /inscript
Navigateur ─► JournalFilter ─► MaintenanceFilter ─► AuthFilter ─► AdminFilter ─► Servlets
                                                  (/etudiant/*)   (/admin/*)        │
                                                                                     │ include
                                               EnteteServlet (/fragments/entete) ◄──┤
                                               PiedServlet   (/fragments/pied)   ◄──┘

DemarrageListener ──(au démarrage)──► crée Donnees (modules, étudiants, inscriptions)
                                       rangé dans le ServletContext sous le nom « donnees »
HttpSession : cne, role, panier, flash
```

| Paquetage | Classes |
|---|---|
| `ma.ensaf.inscript.model` | `Module`, `Etudiant`, `Donnees`, `InscriptionRefusee` |
| `ma.ensaf.inscript.web` | `ModulesServlet`, `RechercheServlet`, `ConnexionServlet`, `DeconnexionServlet`, `DossierServlet`, `PanierServlet`, `InscritsServlet`, `MaintenanceServlet`, `NouveauModuleServlet`, `RapportServlet`, `EnteteServlet`, `PiedServlet`, `Page`, `Html`, `DemarrageListener`, `PresenceListener` |
| `ma.ensaf.inscript.filtre` | `JournalFilter`, `MaintenanceFilter`, `AuthFilter`, `AdminFilter` |
| `ma.ensaf.inscript.outils` | `Rafale` |

### Les règles que nous avons suivies dans tout le code

- Pas de JSP : le HTML est écrit avec `response.getWriter()`, après `setContentType("text/html;charset=UTF-8")`.
- Toute donnée venue de l'utilisateur ou de `Donnees` passe par `Html.echapper()` avant d'être écrite (protection XSS).
- Chaque POST qui modifie quelque chose se termine par une redirection ; seul un formulaire en erreur est réaffiché directement.
- Après `sendError()`, `sendRedirect()` ou `forward()`, un `return;`.
- Chaque règle métier est citée (R1 à R6) en commentaire au-dessus du code qui l'applique.

---

## Mise en place

Nous avons créé le projet Dynamic Web Project (Target runtime **Apache Tomcat v11.0**, Dynamic web module
version **6.1**), copié les sources de `tp1_depart.zip`, puis lancé l'application avec **Run As → Run on Server**.
Le contexte de l'application est `/inscript`.

**Point de contrôle :** la console affiche `>>> Inscript'ENSA demarree : 6 modules` et
`http://localhost:8080/inscript/` affiche le menu du TP.

![Menu du TP](captures/tp1/01_accueil.png)

Pour obtenir les données dans une servlet :

```java
Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
```

---

## Situation 1 — Une servlet, plusieurs URL

### À écrire

Le catalogue répond à deux formes d'URL : `/modules` pour la liste et `/modules/M231` pour un module. Une seule
servlet les traite en lisant l'URL reçue, avec un paramètre facultatif `filiere`, des erreurs 404 explicites et
une ligne de contrôle en bas de chaque page.

### Réalisation — [`ModulesServlet.java`](../src/main/java/ma/ensaf/inscript/web/ModulesServlet.java)

La servlet est mappée sur les deux formes d'URL et n'implémente que `doGet`. C'est `getPathInfo()` qui indique
s'il faut afficher la liste ou un module :

```java
@WebServlet({"/modules", "/modules/*"})
public class ModulesServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
        String pathInfo = req.getPathInfo();

        if (pathInfo == null || pathInfo.equals("/")) {
            afficherListe(req, resp, donnees);                            // /modules ou /modules/
        } else {
            afficherDetail(req, resp, donnees, pathInfo.substring(1));    // /modules/M231
        }
    }
```

Le paramètre `filiere` est contrôlé : toute valeur autre que GI ou GM répond 404, suivi d'un `return` :

```java
if (!donnees.filiereExiste(filiere)) {
    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Filière inconnue : " + filiere);
    return;
}
List<Module> liste = (filiere != null) ? donnees.modulesDe(filiere) : donnees.modules();
```

Le tableau affiche le code (lien vers la fiche), l'intitulé, la filière, le semestre et les places, ou
« complet » :

```java
for (Module m : liste) {
    out.println("<tr>"
            + "<td><a href='" + ctx + "/modules/" + Html.echapper(m.getCode()) + "'>"
            + Html.echapper(m.getCode()) + "</a></td>"
            + "<td>" + Html.echapper(m.getIntitule()) + "</td>"
            + "<td>" + Html.echapper(m.getFiliere()) + "</td>"
            + "<td>" + m.getSemestre() + "</td>"
            + "<td>" + (m.isComplet() ? "complet" : m.getPlaces()) + "</td>"
            + "</tr>");
}
```

Le détail d'un module inconnu répond lui aussi 404 :

```java
private void afficherDetail(HttpServletRequest req, HttpServletResponse resp, Donnees donnees, String code)
        throws ServletException, IOException {
    Module m = donnees.module(code);
    if (m == null) {
        resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Module inconnu : " + code);
        return;
    }
    PrintWriter out = Page.debut(req, resp, m.getCode() + " - " + m.getIntitule());
    out.println("<p>Filière : " + Html.echapper(m.getFiliere()) + "</p>");
    out.println("<p>Semestre : " + m.getSemestre() + "</p>");
    out.println("<p>Places : " + (m.isComplet() ? "complet" : m.getPlaces()) + "</p>");
    ...
    Page.fin(req, resp);
}
```

La ligne de contrôle (`getRequestURI()`, `getServletPath()`, `getPathInfo()`, `getQueryString()`) a d'abord été
écrite en bas de `ModulesServlet`, puis déplacée dans le pied commun à la situation 2.

### Résultat attendu : `/inscript/modules?filiere=GI`

![Catalogue GI](captures/tp1/08_catalogue_GI_cookie.png)

| Catalogue complet `/modules` | Filière GM `/modules?filiere=GM` | Fiche `/modules/M231` |
|---|---|---|
| ![](captures/tp1/02_catalogue.png) | ![](captures/tp1/03_catalogue_GM.png) | ![](captures/tp1/04_detail_M231.png) |

| Module inconnu `/modules/Z999` → 404 | Filière inconnue `/modules?filiere=XX` → 404 |
|---|---|
| ![](captures/tp1/05_module_inconnu_404.png) | ![](captures/tp1/06_filiere_inconnue_404.png) |

### À observer

| URL tapée | `getServletPath()` | `getPathInfo()` | `getQueryString()` | Page obtenue |
|---|---|---|---|---|
| `/inscript/modules` | `/modules` | `null` | `null` | liste de tous les modules (200) |
| `/inscript/modules/` | `/modules` | `/` | `null` | liste de tous les modules (200) |
| `/inscript/modules/M231` | `/modules` | `/M231` | `null` | fiche de M231 (200) |
| `/inscript/modules/M231/inscrits` | `/modules` | `/M231/inscrits` | `null` | 404 « Module inconnu : M231/inscrits » |
| `/inscript/modules?filiere=GM&x=1` | `/modules` | `null` | `filiere=GM&x=1` | liste des modules GM, `x` ignoré (200) |
| `/inscript/modules?filiere=XX` | `/modules` | `null` | `filiere=XX` | 404 « Filière inconnue : XX » |

**POST sur le catalogue :**

```
curl -i -X POST http://localhost:8080/inscript/modules
HTTP/1.1 405
```

Tomcat répond **405 Method Not Allowed** : la méthode POST n'est pas supportée par cette URL.

### Questions

**Q1.1 — Pourquoi une seule servlet pour `/modules` et `/modules/*`, plutôt que deux ?**

La liste et la fiche concernent la même ressource, les modules, et partagent le même code : l'accès à
`Donnees`, la présentation et la gestion des erreurs. Une seule servlet évite de dupliquer ce code et regroupe
tout le catalogue au même endroit ; `getPathInfo()` suffit pour distinguer les deux cas. Avec deux servlets,
chaque modification (une colonne de plus, un message d'erreur) serait à faire deux fois.

**Q1.2 — Paramètre (`/modules?code=M231`) ou chemin (`/modules/M231`) ?**

Le **chemin** convient pour **désigner une ressource** : `/modules/M231` est l'adresse du module M231. Elle peut
être mise en favori, partagée, et répond 404 si la ressource n'existe pas. Le **paramètre** convient pour
**filtrer une liste** : `?filiere=GI` est une option facultative sur la même ressource (la liste des modules),
qu'on peut combiner avec d'autres options.

**Q1.3 — Que se passe-t-il si on retire le `return` qui suit `sendError` ?**

La page reçue ne change pas : le navigateur reçoit toujours la page 404, car `sendError` valide la réponse et
tout ce qui est écrit ensuite est ignoré. Mais **le code qui suit s'exécute quand même** : la servlet continue,
construit la liste et tente d'inclure l'en-tête. C'est une erreur parce que du travail inutile est fait, qu'une
action (poser un cookie, modifier des données) pourrait avoir lieu alors que la requête a été refusée, et que la
suite peut lever une `IllegalStateException` (réponse déjà validée).

**Q1.4 — Pourquoi le POST est-il refusé, alors que nous n'avons écrit aucune ligne pour le refuser ?**

`ModulesServlet` hérite de `HttpServlet`, dont la méthode `service()` aiguille chaque requête vers `doGet`,
`doPost`, etc. selon la méthode HTTP. Nous n'avons redéfini que `doGet` ; l'implémentation par défaut de
`doPost`, héritée de `HttpServlet`, répond **405 Method Not Allowed**.

**Point de contrôle validé :** `/modules`, `/modules?filiere=GM` et `/modules/M231` affichent les bonnes données,
accents compris ; `/modules/Z999` et `/modules?filiere=XX` répondent 404 avec un message clair ; la ligne de
contrôle s'affiche sur chaque page.

---

## Situation 2 — Une servlet dans une servlet

### À écrire

Toutes les pages doivent avoir le même en-tête et le même pied, écrits une seule fois, et la recherche doit
afficher directement le module trouvé. Une servlet en appelle une autre, sans repasser par le navigateur
(`include`, `forward`) ou en l'y renvoyant (`sendRedirect`).

### Réalisation

#### La classe [`Page`](../src/main/java/ma/ensaf/inscript/web/Page.java)

Chaque page s'écrit en trois temps : `Page.debut`, le contenu, puis `Page.fin`.

```java
public final class Page {

    public static PrintWriter debut(HttpServletRequest request, HttpServletResponse response, String titre)
            throws ServletException, IOException {
        // Le type et l'encodage sont fixés par la page appelante : pendant un include,
        // le fragment inclus ne peut plus modifier les en-têtes de la réponse.
        response.setContentType("text/html;charset=UTF-8");
        // Le titre passe à l'en-tête par un attribut de requête : include partage la même requête.
        request.setAttribute("titre", titre);
        PrintWriter out = response.getWriter();
        request.getRequestDispatcher("/fragments/entete").include(request, response);
        return out;
    }

    public static void fin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/fragments/pied").include(request, response);
    }
}
```

Utilisation dans une servlet :

```java
PrintWriter out = Page.debut(request, response, "Catalogue des modules");
// ... le contenu de la page ...
Page.fin(request, response);
```

#### Les fragments [`EnteteServlet`](../src/main/java/ma/ensaf/inscript/web/EnteteServlet.java) et [`PiedServlet`](../src/main/java/ma/ensaf/inscript/web/PiedServlet.java)

L'en-tête écrit le début du document, le menu (Catalogue, recherche, Connexion ou Déconnexion) et le `<h1>`, à
partir de l'attribut de requête `titre`. Un fragment n'est pas une page : ouvert directement, il répond 404.

```java
@WebServlet("/fragments/entete")
public class EnteteServlet extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) ... { ecrire(req, resp); }
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) ... { ecrire(req, resp); }

    private void ecrire(HttpServletRequest req, HttpServletResponse resp) ... {
        if (req.getDispatcherType() != DispatcherType.INCLUDE) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String titre = (String) req.getAttribute("titre");
        HttpSession session = req.getSession(false);          // ne crée pas de session
        String cne = (session != null) ? (String) session.getAttribute("cne") : null;
        ...
        out.println("<!DOCTYPE html>");
        out.println("<html lang='fr'><head><meta charset='UTF-8'>");
        out.println("<title>" + Html.echapper(titre) + " - Inscript'ENSA</title>");
        out.println("</head><body>");
        // menu : Catalogue | recherche | Mon dossier, Mon panier, Déconnexion (POST) ou Connexion
        ...
        out.println("<h1>" + Html.echapper(titre) + "</h1>");
    }
}
```

Le pied affiche la ligne de contrôle de la situation 1, l'année universitaire lue dans `web.xml`, les attributs
`jakarta.servlet.include.request_uri` et `jakarta.servlet.forward.request_uri`, puis ferme le document :

```java
String annee = getServletContext().getInitParameter("anneeUniversitaire");
Object forwardUri = req.getAttribute("jakarta.servlet.forward.request_uri");
Object includeUri = req.getAttribute("jakarta.servlet.include.request_uri");

out.println("<p>ENSA Fès, année universitaire " + Html.echapper(annee) + "</p>");
out.println("<p><code>" + Html.echapper(req.getMethod()) + " "
        + "requestURI = " + Html.echapper(req.getRequestURI())
        + " | servletPath = " + Html.echapper(req.getServletPath())
        + " | pathInfo = " + Html.echapper(String.valueOf(req.getPathInfo()))
        + " | queryString = " + Html.echapper(String.valueOf(req.getQueryString()))
        + "</code></p>");
out.println("<p><code>include.request_uri = " + Html.echapper(String.valueOf(includeUri))
        + " | forward.request_uri = " + Html.echapper(String.valueOf(forwardUri)) + "</code></p>");
out.println("</body></html>");
```

#### La recherche — [`RechercheServlet`](../src/main/java/ma/ensaf/inscript/web/RechercheServlet.java)

Recherche par code ou intitulé, sans tenir compte des majuscules, avec quatre cas :

```java
@WebServlet("/recherche")
public class RechercheServlet extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) ... {
        String q = req.getParameter("q");

        // 1. q absent ou vide : redirection (302, nouvelle requête, l'URL change)
        if (q == null || q.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/modules");
            return;
        }

        String recherche = q.trim().toLowerCase();
        List<Module> trouves = new ArrayList<>();
        for (Module m : donnees.modules()) {
            if (m.getCode().toLowerCase().contains(recherche)
                    || m.getIntitule().toLowerCase().contains(recherche)) {
                trouves.add(m);
            }
        }

        // 2. un seul module : forward (côté serveur, l'URL du navigateur ne change pas)
        if (trouves.size() == 1) {
            req.getRequestDispatcher("/modules/" + trouves.get(0).getCode()).forward(req, resp);
            return;
        }

        // 3. aucun : le message voyage dans un attribut de requête, conservé par le forward
        if (trouves.isEmpty()) {
            req.setAttribute("message", "Aucun module ne correspond à « " + q.trim() + " »");
            req.getRequestDispatcher("/modules").forward(req, resp);
            return;
        }

        // 4. plusieurs : une page de résultats, avec en-tête et pied
        PrintWriter out = Page.debut(req, resp, "Résultats pour « " + q.trim() + " »");
        ...
        Page.fin(req, resp);
    }
}
```

`ModulesServlet` affiche l'attribut `message` s'il est présent :

```java
String message = (String) req.getAttribute("message");
if (message != null) {
    out.println("<p style='color:red; font-weight:bold;'>" + Html.echapper(message) + "</p>");
}
```

### Résultat

| `/recherche?q=jakarta` : forward vers M231 | `/recherche?q=xyz` : message transmis par attribut |
|---|---|
| ![](captures/tp1/11_recherche_jakarta_forward.png) | ![](captures/tp1/13_recherche_xyz_message.png) |

| `/recherche?q=M23` : plusieurs résultats | `/fragments/entete` ouvert directement : 404 |
|---|---|
| ![](captures/tp1/14_recherche_M23_plusieurs.png) | ![](captures/tp1/15_fragment_entete_404.png) |

### À observer

**E1 — `/inscript/recherche?q=jakarta`.** L'URL affichée par le navigateur reste
`/inscript/recherche?q=jakarta`, mais la page affichée est la fiche de M231. La ligne de contrôle donne :
`requestURI = /inscript/modules/M231`, `servletPath = /modules`, `pathInfo = /M231`, `queryString = q=jakarta`.
L'attribut `jakarta.servlet.forward.request_uri` contient **`/inscript/recherche`** : l'URI de la requête
d'origine, avant le forward (capture ci-dessus).

**E2 — `/inscript/recherche?q=`.** Deux requêtes HTTP : `GET /inscript/recherche?q=` répond **302** avec
l'en-tête **`Location: /inscript/modules`**, puis le navigateur envoie `GET /inscript/modules`, qui répond
**200**. L'URL du navigateur devient `/inscript/modules`.

**E3 — `?q=xyz` avec `sendRedirect`.** Avec le forward, le message « Aucun module ne correspond à « xyz » »
s'affiche. Avec un `sendRedirect` vers `/modules`, le message **disparaît** : la redirection crée une nouvelle
requête et l'attribut posé sur la première est perdu. Nous avons remis le forward.

**E4 — `getRequestURI()` et `jakarta.servlet.include.request_uri` dans le pied.** `getRequestURI()` vaut
`/inscript/modules` : il désigne **la page**. `jakarta.servlet.include.request_uri` vaut
`/inscript/fragments/pied` : il désigne **le fragment**.

**E5 — `println("avant le forward")` avant le forward d'un résultat unique.** Le texte **n'apparaît pas** : le
forward efface le tampon de la réponse qui n'a pas encore été envoyé. Avec `response.flushBuffer()` entre le
`println` et le forward, le navigateur reçoit **uniquement « avant le forward »** (réponse 200 tronquée) : la
réponse est déjà validée, le forward est impossible et la console affiche une `IllegalStateException`
(« Cannot forward after response has been committed »). Nous avons retiré ces lignes.

**E6 — `setStatus(500)` et `setHeader("X-Test", "1")` dans `EnteteServlet`.** Le navigateur reçoit **200**, et
**sans en-tête `X-Test`** : pendant un `include`, le conteneur ignore les modifications du statut et des en-têtes
faites par la ressource incluse. Lignes retirées.

**E7 — `/inscript/fragments/entete` ouvert directement.** Avant le contrôle du point 5, un morceau de page
s'affiche : le menu et un titre par défaut, sans le reste du document. Après le contrôle : **404**.

| Avant le contrôle | Après le contrôle |
|---|---|
| ![](captures/tp1/61_E7_entete_sans_controle.png) | ![](captures/tp1/15_fragment_entete_404.png) |

### Questions

**Q2.1 — Tableau comparatif**

| | include | forward | sendRedirect |
|---|---|---|---|
| Qui envoie la requête suivante ? | le serveur (appel interne) | le serveur (appel interne) | le navigateur |
| Combien d'allers-retours HTTP ? | 1 | 1 | 2 (302, puis nouvelle requête) |
| L'URL du navigateur change-t-elle ? | non | non | oui |
| Les attributs de requête sont-ils conservés ? | oui (même requête) | oui (même requête) | non (nouvelle requête) |
| Qui fixe le statut et les en-têtes ? | la servlet appelante ; l'incluse ne peut pas (E6) | la servlet cible | la première fixe 302 et `Location`, la seconde fixe les siens |
| Que devient ce qui était déjà écrit ? | conservé, la ressource incluse écrit à la suite | effacé (E5) ; exception si déjà envoyé | ignoré, la réponse 302 n'a pas de contenu utile |

**Q2.2 — Pourquoi `setContentType` est-il appelé dans `Page.debut`, et pas dans `EnteteServlet` ?**

Parce que `EnteteServlet` est appelée par un `include`, et qu'une ressource incluse **ne peut pas modifier les
en-têtes de la réponse** : son `setContentType` serait ignoré (E6). Le type et l'encodage doivent être fixés par
la servlet qui possède la réponse, **avant** le premier `getWriter()`, sinon l'encodage UTF-8 ne s'appliquerait
pas et les accents seraient abîmés.

**Q2.3 — Pendant un include, `request.getServletPath()` donne-t-il le chemin de la page ou celui du fragment ?**

Celui de **la page** (`/modules`), comme le montre le pied. Pendant un include, les méthodes de la requête
continuent de décrire la requête d'origine. Une servlet incluse qui veut savoir « qui elle est » doit lire les
attributs `jakarta.servlet.include.servlet_path` ou `jakarta.servlet.include.request_uri`.

**Q2.4 — Une servlet fait un forward vers sa propre URL.**

Prévision : une récursion sans fin, puisque chaque forward rappelle la même servlet, qui refait le même forward.
Vérification avec une servlet de test `/boucle` qui fait `forward("/boucle")` : la page répond **500 Internal
Server Error**, cause **`java.lang.StackOverflowError`**. Il n'y a qu'une seule requête HTTP : toute la
récursion a lieu dans le même thread, côté serveur, jusqu'à épuisement de la pile.

![Forward vers sa propre URL](captures/tp1/60_Q24_forward_vers_soi_meme.png)

**Point de contrôle validé :** toutes les pages ont le même en-tête et le même pied, écrits une seule fois ;
`/fragments/entete` ouvert directement répond 404 ; la recherche couvre ses quatre cas, dont le message transmis
par attribut.

---

## Situation 3 — Se souvenir d'un étudiant

### À écrire

HTTP oublie tout entre deux requêtes. Pour qu'un étudiant se connecte, remplisse un panier sur plusieurs pages
puis le valide, il faut une **session** ; pour retenir ses préférences, un **cookie**.

### Réalisation

#### Connexion — [`ConnexionServlet`](../src/main/java/ma/ensaf/inscript/web/ConnexionServlet.java)

En GET, le formulaire avec les champs `identifiant` et `motDePasse`. En POST :

```java
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {

    Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");
    String identifiant = req.getParameter("identifiant");
    String motDePasse = req.getParameter("motDePasse");

    boolean admin = donnees.estAdmin(identifiant, motDePasse);
    boolean etudiant = !admin && donnees.connecter(identifiant, motDePasse);

    if (!admin && !etudiant) {
        // formulaire en erreur : réaffiché directement, sans redirection
        afficherFormulaire(req, resp, identifiant, "CNE ou mot de passe incorrect");
        return;
    }

    // E2 : changeSessionId() change l'identifiant de la session mais garde son contenu.
    // On jette donc l'ancienne session (et le panier qu'elle contient) avant de connecter.
    HttpSession ancienne = req.getSession(false);
    if (ancienne != null) {
        ancienne.invalidate();
    }
    HttpSession session = req.getSession();   // nouvelle session, vide
    req.changeSessionId();                     // nouvel identifiant après l'authentification

    if (admin) {
        session.setAttribute("role", "admin");
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
        return;
    }
    session.setAttribute("cne", identifiant);   // PresenceListener : +1
    session.setAttribute("role", "etudiant");
    session.setAttribute("panier", new ArrayList<String>());
    resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
}
```

#### Déconnexion — [`DeconnexionServlet`](../src/main/java/ma/ensaf/inscript/web/DeconnexionServlet.java)

En POST seulement ; le bouton est dans l'en-tête.

```java
@WebServlet("/deconnexion")
public class DeconnexionServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) ... {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        resp.sendRedirect(req.getContextPath() + "/modules");
    }
}
```

#### Panier — [`PanierServlet`](../src/main/java/ma/ensaf/inscript/web/PanierServlet.java)

Le panier est une `List<String>` de codes rangée dans la session. Chaque POST (`ajouter`, `retirer`, `valider`)
se termine par une redirection. La validation appelle `donnees.inscrire` pour chaque module ; un refus
n'arrête pas les autres :

```java
} else if ("valider".equals(action)) {
    int validees = 0;
    List<String> refus = new ArrayList<>();
    for (String c : panier) {
        try {
            donnees.inscrire(cne, c);          // R1, R2, R3 vérifiées dans Donnees
            validees++;
        } catch (InscriptionRefusee e) {
            refus.add(e.getMessage());         // un refus n'arrête pas les autres
        }
    }
    panier.clear();

    String flash = validees + " inscription(s) validée(s).";
    if (!refus.isEmpty()) {
        flash += " Refusées : " + String.join(" ; ", refus);
    }
    session.setAttribute("flash", flash);

    // Post/Redirect/Get : F5 sur le dossier ne renvoie qu'un GET, jamais la validation
    resp.sendRedirect(req.getContextPath() + "/etudiant/dossier");
    return;
}
resp.sendRedirect(req.getContextPath() + "/etudiant/panier");
```

Sur la fiche d'un module, le bouton **Ajouter à mon panier** n'apparaît que si un étudiant est connecté et que
le module n'est pas complet :

```java
HttpSession session = req.getSession(false);
if (session != null && session.getAttribute("cne") != null && !m.isComplet()) {
    out.println("<form action='" + req.getContextPath() + "/etudiant/panier' method='post'>");
    out.println("<input type='hidden' name='action' value='ajouter'>");
    out.println("<input type='hidden' name='code' value='" + Html.echapper(m.getCode()) + "'>");
    out.println("<input type='submit' value='Ajouter à mon panier'>");
    out.println("</form>");
}
```

#### Dossier — [`DossierServlet`](../src/main/java/ma/ensaf/inscript/web/DossierServlet.java)

Identité, inscriptions, taille du panier, nombre d'étudiants connectés, identifiant et durée de vie de la
session. Le message flash est affiché une fois, puis effacé. Le CNE vient toujours de la session, jamais de
l'URL : un étudiant ne voit que son propre dossier (**R6**).

```java
String flash = (String) session.getAttribute("flash");
if (flash != null) {
    out.println("<p>" + Html.echapper(flash) + "</p>");
    session.removeAttribute("flash");
}
...
AtomicInteger connectes = (AtomicInteger) getServletContext().getAttribute("connectes");
out.println("<p>Panier : " + nbPanier + " module(s). Étudiants connectés : " + connectes.get() + "</p>");
out.println("<p>Session " + Html.echapper(session.getId())
        + ", expire après " + session.getMaxInactiveInterval() + " s d'inactivité</p>");
```

#### Cookie `derniereFiliere` — dans `ModulesServlet`

`/modules` sans paramètre affiche la dernière filière choisie ; `?filiere=toutes` supprime le cookie. Le cookie
n'est posé qu'après validation de la filière :

```java
if ("toutes".equals(filiere)) {
    supprimerCookie(req, resp);                    // setMaxAge(0), même chemin
    filiere = null;
} else if (filiere != null && !filiere.isBlank()) {
    if (!donnees.filiereExiste(filiere)) {
        resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Filière inconnue : " + filiere);
        return;
    }
    Cookie c = new Cookie("derniereFiliere", filiere);
    c.setMaxAge(30 * 24 * 60 * 60);                // 30 jours
    c.setHttpOnly(true);
    c.setPath(req.getContextPath());
    resp.addCookie(c);
} else {
    filiere = lireCookie(req);                     // pas de paramètre : dernière filière choisie
}
```

#### Compteur de connectés — [`PresenceListener`](../src/main/java/ma/ensaf/inscript/web/PresenceListener.java)

```java
@WebListener
public class PresenceListener implements ServletContextListener, HttpSessionAttributeListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute("connectes", new AtomicInteger(0));
    }

    @Override
    public void attributeAdded(HttpSessionBindingEvent event) {
        if ("cne".equals(event.getName())) {
            AtomicInteger connectes = (AtomicInteger) event.getSession().getServletContext().getAttribute("connectes");
            if (connectes != null) {
                connectes.incrementAndGet();
            }
        }
    }

    @Override
    public void attributeRemoved(HttpSessionBindingEvent event) {
        if ("cne".equals(event.getName())) {
            AtomicInteger connectes = (AtomicInteger) event.getSession().getServletContext().getAttribute("connectes");
            if (connectes != null && connectes.get() > 0) {
                connectes.decrementAndGet();
            }
        }
    }
}
```

`attributeRemoved` est appelé aussi bien à la déconnexion (`invalidate()`) qu'à l'expiration de la session.

#### [`web.xml`](../src/main/webapp/WEB-INF/web.xml)

```xml
<session-config>
    <session-timeout>15</session-timeout>
    <cookie-config>
        <http-only>true</http-only>
    </cookie-config>
</session-config>
```

### Résultat attendu : le panier de Salma, avec M231, M233 et M311

![Panier de Salma](captures/tp1/23_panier_salma_M231_M233_M311.png)

### Résultat attendu : le dossier après la validation de ce panier (message flash)

![Dossier après validation](captures/tp1/24_dossier_message_flash.png)

### À observer

**E1 — Cookies.** Sur `/connexion` avant de se connecter, **aucun JSESSIONID** : aucune page publique ne crée de
session, car l'en-tête utilise `getSession(false)`. Après la connexion, un cookie **JSESSIONID** apparaît, marqué
**HttpOnly**.

**E2 — Salma, puis Hajar dans le même navigateur.** Salma met M232 dans son panier, puis Hajar se connecte sans
que Salma se soit déconnectée. Avec seulement `getSession()` et `changeSessionId()`, le JSESSIONID change
(`6945D6…` → `717CAA…`), mais **le panier de Hajar contient M232**, le panier de Salma.
`changeSessionId()` change l'identifiant de la session sans toucher à son contenu : `cne` est remplacé, le
panier reste. Nous avons corrigé `ConnexionServlet` : l'ancienne session est invalidée avant de connecter le
nouvel utilisateur. Après correction, le JSESSIONID change (`9564C4…` → `26603F…`) et le panier de Hajar est
**vide**.

| Avant correction : Hajar voit M232 | Après correction : panier vide |
|---|---|
| ![](captures/tp1/63_E2_panier_hajar_avant_correction.png) | ![](captures/tp1/26_E2_panier_hajar_vide.png) |

**E3 — Un navigateur normal et une fenêtre privée, deux étudiants.** Chaque navigateur a son propre cookie
JSESSIONID, donc sa propre session : **deux paniers indépendants**. Le compteur de connectés vaut 1 après la
connexion de Salma, **2** après celle de Youssef, et redescend à **1** quand Youssef se déconnecte.

**E4 — JSESSIONID supprimé dans F12, puis rechargement du panier.** Le navigateur n'envoie plus de cookie, le
serveur ne retrouve plus la session : nous sommes **redirigés vers `/connexion`**. L'ancienne session reste en
mémoire côté serveur jusqu'à son expiration.

**E5 — M231, M233 et M311 dans le panier de Salma, Valider, puis F5.** Message : **« 1 inscription(s)
validée(s). Refusées : M233 est complet ; M311 n'est pas un module de la filière GI »** (R3 et R1). F5 recharge
seulement le GET du dossier : rien n'est revalidé, et le message flash a disparu.

![Dossier après F5](captures/tp1/25_dossier_apres_F5.png)

**E6 — Connexion ratée.** Au départ, l'en-tête et le pied **n'apparaissaient pas** sur le formulaire réaffiché
après une erreur. Cette page est produite pendant un **POST** : pendant l'include, la méthode reste POST, donc le
conteneur appelle `doPost` du fragment. Les fragments n'avaient que `doGet` : l'erreur 405 produite par défaut est
ignorée pendant un include, et rien n'est écrit. Nous avons ajouté `doPost` à `EnteteServlet` et `PiedServlet`,
qui appellent la même méthode d'écriture que `doGet`.

| Fragments sans `doPost` | Fragments avec `doPost` |
|---|---|
| ![](captures/tp1/62_E6_connexion_ratee_sans_doPost.png) | ![](captures/tp1/19_connexion_ratee_E6.png) |

**E7 — `session-timeout` à 1, Salma inactive pendant 3 minutes.** Salma et Youssef se connectent ; le dossier de
Youssef, rechargé toutes les 15 secondes, affiche **2** connectés jusqu'à 60 s, puis **1** à 75 s après la
dernière action de Salma. À l'expiration, Tomcat invalide la session, retire l'attribut `cne`, et
`attributeRemoved` décrémente le compteur. Le passage ne tombe pas pile à 60 s parce que les sessions expirées
sont recherchées par un thread de fond de Tomcat, à intervalles réguliers. Quand Salma revient, elle est
redirigée vers `/connexion` : sa session n'existe plus. Valeur remise à 15.

| 2 connectés (Salma et Youssef) | 1 connecté, après l'expiration de la session de Salma |
|---|---|
| ![](captures/tp1/65_E7_compteur_2.png) | ![](captures/tp1/66_E7_compteur_1_apres_expiration.png) |

### Questions

**Q3.1 — À quoi sert `changeSessionId()` juste après la connexion ? Quelle attaque empêche-t-il ?**

Il donne à la session un **nouvel identifiant au moment où elle devient authentifiée**. Il empêche la **fixation
de session** : un attaquant fait utiliser à la victime un JSESSIONID qu'il connaît (lien piégé, cookie imposé) ;
si l'identifiant ne changeait pas à la connexion, l'attaquant se retrouverait connecté avec le compte de la
victime. Après `changeSessionId()`, l'ancien identifiant ne vaut plus rien.

**Q3.2 — Pourquoi ranger le panier dans la session plutôt que dans un cookie ? Deux raisons.**

1. **Sécurité** : un cookie est stocké chez le client et peut être lu ou modifié (F12). Le panier doit rester sous
   le contrôle du serveur ; avec la session, le client n'a qu'un identifiant opaque.
2. **Taille et trafic** : un cookie est limité à environ 4 Ko et renvoyé avec chaque requête. Avec la session,
   seul le JSESSIONID circule, et le panier peut contenir des objets Java sans encodage particulier.

**Q3.3 — Pourquoi la déconnexion n'accepte-t-elle que POST ? Que répond Tomcat à un `GET /inscript/deconnexion` ?**

Parce que la déconnexion **modifie l'état** du serveur, ce qu'une requête GET ne doit pas faire. Un GET peut être
déclenché sans action volontaire de l'utilisateur : préchargement par le navigateur, robot, ou une image
`<img src=".../deconnexion">` placée sur un autre site (attaque CSRF). Tomcat répond **405 Method Not Allowed** à
un `GET /inscript/deconnexion`.

**Q3.4 — L'en-tête appelle `getSession(false)`. Qu'arriverait-il avec `getSession()`, pour un site visité par 1500 étudiants ?**

`getSession()` **crée** une session si elle n'existe pas. L'en-tête étant inclus dans toutes les pages, chaque
visiteur anonyme, chaque robot et chaque client sans cookie recevrait une session, conservée en mémoire pendant
15 minutes. Avec 1500 étudiants et tous les visiteurs du catalogue, cela représente des milliers de sessions
inutiles : de la mémoire gaspillée et un serveur plus facile à saturer. `getSession(false)` lit la session si
elle existe, sans en créer.

**Q3.5 — Deux onglets du même navigateur partagent-ils le panier ? Pourquoi ?**

**Oui** : un module ajouté dans un onglet apparaît dans l'autre. Les onglets d'un même navigateur partagent les
mêmes cookies, donc envoient le **même JSESSIONID** et désignent la même session côté serveur. Seuls une fenêtre
privée ou un autre navigateur ont leurs propres cookies.

**Point de contrôle validé :** connexion, déconnexion, panier (ajouter, retirer, valider) et dossier
fonctionnent ; les refus de `inscrire()` s'affichent avec leur message et F5 ne revalide jamais ; le compteur
d'étudiants connectés monte, puis descend à la déconnexion ; le cookie `derniereFiliere` est retenu d'une visite
à l'autre.

---

## Situation 4 — Les filtres

### À écrire

Ce qui concerne beaucoup de pages (tracer les requêtes, fermer le site pour maintenance, contrôler l'accès)
s'écrit une fois, dans un filtre qui s'exécute avant et après les servlets qu'il couvre.

### Réalisation

#### Les quatre filtres (paquetage `filtre`)

[`JournalFilter`](../src/main/java/ma/ensaf/inscript/filtre/JournalFilter.java) — trace chaque requête avant et
après la servlet :

```java
public class JournalFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        long debut = System.currentTimeMillis();
        String uri = req.getRequestURI();

        System.out.println("--> " + req.getMethod() + " " + uri);        // avant la servlet
        chain.doFilter(request, response);                                // la suite de la chaîne
        long duree = System.currentTimeMillis() - debut;                  // après la servlet
        System.out.println("<-- " + resp.getStatus() + " " + uri + " en " + duree + " ms");
    }
}
```

[`MaintenanceFilter`](../src/main/java/ma/ensaf/inscript/filtre/MaintenanceFilter.java) — ferme le site, sauf
l'administration et la connexion :

```java
Boolean maintenance = (Boolean) req.getServletContext().getAttribute("maintenance");
if (Boolean.TRUE.equals(maintenance)) {
    String chemin = req.getRequestURI().substring(req.getContextPath().length());
    boolean autorise = chemin.startsWith("/admin/")
            || chemin.equals("/connexion")
            || chemin.startsWith("/fragments/");
    if (!autorise) {
        resp.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Inscript'ENSA est en maintenance");
        return;                                   // chain.doFilter n'est pas appelé
    }
}
chain.doFilter(request, response);
```

[`AuthFilter`](../src/main/java/ma/ensaf/inscript/filtre/AuthFilter.java) — `/etudiant/*` réservé aux étudiants
connectés :

```java
HttpSession session = req.getSession(false);
String cne = (session != null) ? (String) session.getAttribute("cne") : null;
if (cne == null) {
    resp.sendRedirect(req.getContextPath() + "/connexion");
    return;
}
chain.doFilter(request, response);
```

[`AdminFilter`](../src/main/java/ma/ensaf/inscript/filtre/AdminFilter.java) — `/admin/*` réservé à
l'administrateur (**R5**) :

```java
HttpSession session = req.getSession(false);
String role = (session != null) ? (String) session.getAttribute("role") : null;
if (!"admin".equals(role)) {
    resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Réservé à l'administrateur");
    return;
}
chain.doFilter(request, response);
```

#### Déclaration dans [`web.xml`](../src/main/webapp/WEB-INF/web.xml), sans annotation, dans l'ordre Journal, Maintenance, Auth, Admin

```xml
<filter>
    <filter-name>JournalFilter</filter-name>
    <filter-class>ma.ensaf.inscript.filtre.JournalFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>JournalFilter</filter-name>
    <url-pattern>/*</url-pattern>
</filter-mapping>

<filter>
    <filter-name>MaintenanceFilter</filter-name>
    <filter-class>ma.ensaf.inscript.filtre.MaintenanceFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>MaintenanceFilter</filter-name>
    <url-pattern>/*</url-pattern>
</filter-mapping>

<filter>
    <filter-name>AuthFilter</filter-name>
    <filter-class>ma.ensaf.inscript.filtre.AuthFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>AuthFilter</filter-name>
    <url-pattern>/etudiant/*</url-pattern>
</filter-mapping>

<filter>
    <filter-name>AdminFilter</filter-name>
    <filter-class>ma.ensaf.inscript.filtre.AdminFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>AdminFilter</filter-name>
    <url-pattern>/admin/*</url-pattern>
    <dispatcher>REQUEST</dispatcher>
    <dispatcher>FORWARD</dispatcher>
</filter-mapping>
```

#### Les pages d'administration (paquetage `web`)

[`InscritsServlet`](../src/main/java/ma/ensaf/inscript/web/InscritsServlet.java) sur `/admin/inscrits` : un
tableau des modules avec leur nombre d'inscrits et leurs places restantes, et le bouton de maintenance. Avec
`?code=M231`, la liste des inscrits à ce module.

```java
for (Module m : donnees.modules()) {
    out.println("<tr><td><a href='" + ctx + "/admin/inscrits?code=" + Html.echapper(m.getCode()) + "'>"
            + Html.echapper(m.getCode()) + "</a></td>"
            + "<td>" + Html.echapper(m.getIntitule()) + "</td>"
            + "<td>" + donnees.inscritsA(m.getCode()).size() + "</td>"
            + "<td>" + m.getPlaces() + "</td></tr>");
}
boolean maintenance = Boolean.TRUE.equals(getServletContext().getAttribute("maintenance"));
out.println("<form action='" + ctx + "/admin/maintenance' method='post'>"
        + "<p>Maintenance : <strong>" + (maintenance ? "activée" : "désactivée") + "</strong> "
        + "<input type='submit' value='" + (maintenance ? "Désactiver" : "Activer") + " la maintenance'>"
        + "</p></form>");
```

[`MaintenanceServlet`](../src/main/java/ma/ensaf/inscript/web/MaintenanceServlet.java) sur `/admin/maintenance`,
en POST : bascule l'attribut de contexte, puis redirige.

```java
@WebServlet("/admin/maintenance")
public class MaintenanceServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) ... {
        Boolean maintenance = (Boolean) getServletContext().getAttribute("maintenance");
        boolean nouvelEtat = (maintenance == null) ? true : !maintenance;
        getServletContext().setAttribute("maintenance", nouvelEtat);
        resp.sendRedirect(req.getContextPath() + "/admin/inscrits");
    }
}
```

[`NouveauModuleServlet`](../src/main/java/ma/ensaf/inscript/web/NouveauModuleServlet.java) sur
`/admin/modules/nouveau` : un formulaire contrôlé champ par champ. En cas d'erreur, il est réaffiché avec les
valeurs saisies et un message par champ ; en cas de succès, le module est ajouté puis on redirige vers sa fiche.

```java
String code = valeurs.get("code");
if (!code.matches("[A-Z][0-9]{3}")) {
    erreurs.put("code", "Une lettre majuscule et trois chiffres (ex. M231)");
} else if (donnees.module(code) != null) {
    erreurs.put("code", "Le module " + code + " existe déjà");
}
if (intitule.isEmpty()) {
    erreurs.put("intitule", "L'intitulé est obligatoire");
}
if (!donnees.filiereExiste(filiere)) {
    erreurs.put("filiere", "GI ou GM");
}
int semestre = entier(valeurs.get("semestre"));
if (semestre < 1 || semestre > 10) {
    erreurs.put("semestre", "Un nombre de 1 à 10");
}
int places = entier(valeurs.get("places"));
if (places < 0) {
    erreurs.put("places", "Un nombre positif ou nul");
}

if (!erreurs.isEmpty()) {
    afficherFormulaire(req, resp, valeurs, erreurs);      // seul cas où un POST est réaffiché
    return;
}
donnees.ajouterModule(new Module(code, intitule, filiere, semestre, places));
resp.sendRedirect(req.getContextPath() + "/modules/" + code);
```

[`RapportServlet`](../src/main/java/ma/ensaf/inscript/web/RapportServlet.java), le raccourci recopié tel quel :

```java
@WebServlet("/rapport")
public class RapportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/admin/inscrits?code=M231")
               .forward(request, response);
    }
}
```

### Résultat attendu : `/admin/inscrits`, connecté en administrateur

![Administration](captures/tp1/30_admin_inscrits.png)

### Résultat attendu : le formulaire de création, envoyé avec cinq erreurs

![Formulaire avec cinq erreurs](captures/tp1/34_nouveau_module_5_erreurs.png)

### À observer

**E1 — Codes HTTP.** `/admin/inscrits` : sans être connecté **403**, connecté en Salma **403**, connecté en
admin **200**. `/etudiant/panier` sans être connecté : **302** vers `/connexion`.

| Salma sur `/admin/inscrits` → 403 | Inscrits à M231, en administrateur |
|---|---|
| ![](captures/tp1/27_salma_admin_403.png) | ![](captures/tp1/31_admin_inscrits_M231.png) |

**E2 — Maintenance activée.** `/modules` répond **503** « Inscript'ENSA est en maintenance » ; `/connexion`
répond **200** ; `/admin/inscrits` répond **200** à l'administrateur. Dans la console, pour `/modules` :
`--> GET /inscript/modules` puis `<-- 503 /inscript/modules en 0 ms`. Le Journal, placé avant Maintenance,
trace aussi la requête refusée, avec son statut 503. Maintenance désactivée ensuite.

| Maintenance activée (administration) | `/modules` → 503 |
|---|---|
| ![](captures/tp1/36_maintenance_activee.png) | ![](captures/tp1/37_maintenance_modules_503.png) |

![Console : la requête refusée est tracée par le Journal](captures/tp1/73_console_journal_503_maintenance.png)

**E3 — `filter-mapping` de Maintenance placé avant celui de Journal.** Maintenance activée, `/modules` répond
toujours 503, mais **ne produit plus aucune ligne** dans la console : entre l'activation et la désactivation de
la maintenance (`POST /inscript/admin/maintenance`), seules les requêtes d'administration apparaissent.
Maintenance répond 503 sans appeler `chain.doFilter`, donc Journal, placé après lui dans la chaîne, n'est jamais
exécuté. L'ordre des `<filter-mapping>` est l'ordre d'exécution. Ordre initial remis.

![Console : aucune ligne pour /modules quand Maintenance passe avant Journal](captures/tp1/74_E3_console_maintenance_avant_journal.png)

**E4 — `chain.doFilter` commenté dans `AuthFilter`.** Connectés, `/etudiant/dossier` répond **200 avec une page
vide** (0 octet). Le filtre ne rejette pas la requête, mais ne la transmet pas non plus : la servlet n'est jamais
appelée et personne n'écrit la réponse. Ligne remise.

**E5 — `/inscript/rapport` sans être connecté.** Sans les lignes `<dispatcher>`, `/rapport` répond **200** et
la liste des inscrits à M231 s'affiche à un visiteur anonyme. `RapportServlet` a une URL
publique et fait un **forward** vers `/admin/inscrits` ; or, par défaut, un filtre ne s'applique qu'aux
requêtes de type `REQUEST`, pas aux forwards : AdminFilter n'est donc pas exécuté. Correction dans `web.xml`,
sans toucher au Java : `<dispatcher>REQUEST</dispatcher>` et `<dispatcher>FORWARD</dispatcher>` dans le
`filter-mapping` d'AdminFilter. Vérification : anonyme **403**, administrateur **200**.

| Sans les dispatchers : anonyme → 200 | Avec les dispatchers : anonyme → 403 |
|---|---|
| ![](captures/tp1/64_E5_rapport_anonyme_sans_dispatcher.png) | ![](captures/tp1/18_rapport_anonyme_403.png) |

![/rapport en administrateur → 200](captures/tp1/32_rapport_admin_200.png)

**E6 — Création de modules.** Avec le code `m9`, un intitulé vide, la filière `XX`, le semestre `12` et `-1`
place : **cinq messages**, et les valeurs saisies sont conservées (capture du résultat attendu ci-dessus).
Puis M299 « Test de charge », GI, semestre 3, 1 place : redirection vers `/modules/M299`.

![M299 créé](captures/tp1/35_M299_cree.png)

### Questions

**Q4.1 — Pourquoi déclarer les filtres dans `web.xml` plutôt qu'avec `@WebFilter`, dès qu'il y en a plusieurs ?**

Parce que l'**ordre** des filtres compte (E3) et que les annotations ne permettent pas de le fixer : la
spécification ne garantit pas l'ordre d'exécution des filtres annotés. Dans `web.xml`, l'ordre des
`<filter-mapping>` est l'ordre d'exécution. De plus, toute la configuration des filtres est visible à un seul
endroit et modifiable sans recompiler.

**Q4.2 — Redirection vers `/connexion`, 401, 403 : quand répondre chacun ?**

- **Redirection vers `/connexion`** : l'utilisateur n'est pas authentifié et utilise l'application avec un
  navigateur ; on l'emmène vers le formulaire de connexion (cas de `AuthFilter`).
- **401 Unauthorized** : l'utilisateur n'est pas authentifié, pour un client qui gère lui-même
  l'authentification (API REST, authentification HTTP) ; la réponse indique comment s'authentifier.
- **403 Forbidden** : l'utilisateur est connu mais **n'a pas le droit** ; se reconnecter ne changera rien
  (cas de `AdminFilter` : Salma connectée qui ouvre `/admin/inscrits`).

**Q4.3 — Le problème du raccourci peut-il se produire avec un include ? Avec un sendRedirect ?**

- **Avec un include : oui.** Par défaut, un filtre ne s'applique qu'aux requêtes `REQUEST`. Un include vers
  `/admin/…` depuis une URL publique contournerait AdminFilter de la même manière ; il faudrait ajouter
  `<dispatcher>INCLUDE</dispatcher>`.
- **Avec un sendRedirect : non.** Le navigateur envoie une **nouvelle requête** vers `/admin/inscrits`, de type
  `REQUEST` : AdminFilter s'applique normalement et répond 403.

**Q4.4 — Une servlet publique qui appellerait directement `donnees.ajouterModule(...)` serait-elle bloquée ?**

**Non.** AdminFilter protège des **URL**, pas des **actions** : il ne s'exécute que pour `/admin/*`. Une servlet
publique qui appelle directement la méthode métier contourne complètement le contrôle. Il faudrait aussi vérifier
le rôle dans la couche métier, au plus près de l'action (dans `Donnees`, puis dans un service sécurisé au TP 4) :
c'est la défense en profondeur.

**Point de contrôle validé :** la console trace chaque requête avec son statut et sa durée ; `/etudiant/*`
redirige vers la connexion et `/admin/*` répond 403, sauf à l'administrateur ; la maintenance ferme le site sauf
l'administration et la connexion ; `/rapport` répond 403 à un visiteur anonyme ; le formulaire de création refuse
les cinq erreurs et garde les valeurs saisies.

![Trace du JournalFilter dans la console](captures/tp1/70_console_journal.png)

---

## Situation 5 — Cycle de vie, configuration et concurrence

### À écrire

Le jour des inscriptions, des centaines d'étudiants valident leur panier à la même minute, chacun dans un thread
de Tomcat. Deux threads peuvent constater « il reste une place » avant que l'un d'eux ne la retire. Il s'agit de
provoquer cette course, de la mesurer, puis de l'empêcher.

### Réalisation

#### Deux `context-param` dans [`web.xml`](../src/main/webapp/WEB-INF/web.xml)

```xml
<context-param>
    <param-name>anneeUniversitaire</param-name>
    <param-value>2026-2027</param-value>
</context-param>
<context-param>
    <param-name>delaiVerificationMs</param-name>
    <param-value>0</param-value>
</context-param>
```

`anneeUniversitaire` est affichée dans le pied (`getServletContext().getInitParameter("anneeUniversitaire")`).

#### [`DemarrageListener`](../src/main/java/ma/ensaf/inscript/web/DemarrageListener.java)

```java
@WebListener
public class DemarrageListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        Donnees donnees = new Donnees();

        // le délai vient de web.xml, pas du code
        String delai = ctx.getInitParameter("delaiVerificationMs");
        if (delai != null) {
            try {
                donnees.setDelaiVerificationMs(Integer.parseInt(delai.trim()));
            } catch (NumberFormatException e) {
                System.out.println(">>> delaiVerificationMs invalide : " + delai + " (0 utilisé)");
            }
        }

        ctx.setAttribute("donnees", donnees);
        System.out.println(">>> Inscript'ENSA demarree : " + donnees.modules().size()
                + " modules (delaiVerificationMs = " + delai + ")");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Donnees donnees = (Donnees) sce.getServletContext().getAttribute("donnees");
        int n = (donnees != null) ? donnees.nombreInscriptions() : 0;
        System.out.println(">>> Inscript'ENSA arretee : " + n + " inscription(s) pendant l'execution");
    }
}
```

#### `init()`, `destroy()` et `loadOnStartup` dans [`PanierServlet`](../src/main/java/ma/ensaf/inscript/web/PanierServlet.java)

```java
@WebServlet(urlPatterns = "/etudiant/panier", loadOnStartup = 1)
public class PanierServlet extends HttpServlet {

    @Override
    public void init() throws ServletException {
        System.out.println(">>> PanierServlet.init()");
    }

    @Override
    public void destroy() {
        System.out.println(">>> PanierServlet.destroy()");
    }
    ...
}
```

#### La méthode `inscrire` de [`Donnees`](../src/main/java/ma/ensaf/inscript/model/Donnees.java), corrigée avec `synchronized`

Le délai simule le temps d'une vérification en base, **entre** « il reste une place » et « je la retire ».
`synchronized` rend ces deux étapes indivisibles : un seul thread à la fois exécute `inscrire`.

```java
public synchronized void inscrire(String cne, String codeModule) throws InscriptionRefusee {
    Etudiant e = etudiants.get(cne);
    Module m = modules.get(codeModule);
    if (e == null || m == null) {
        throw new InscriptionRefusee("Étudiant ou module inconnu");
    }

    // R1 : un étudiant ne s'inscrit qu'aux modules de sa filière
    if (!m.getFiliere().equals(e.getFiliere())) {
        throw new InscriptionRefusee(m.getCode() + " n'est pas un module de la filière " + e.getFiliere());
    }

    // R2 : jamais deux fois au même module
    List<Module> mesInscriptions = inscriptions.computeIfAbsent(cne, k -> new ArrayList<>());
    for (Module ins : mesInscriptions) {
        if (ins.getCode().equals(codeModule)) {
            throw new InscriptionRefusee("Déjà inscrit(e) à " + m.getCode());
        }
    }

    // R3 : jamais à un module complet (« il reste une place »)
    if (m.isComplet()) {
        throw new InscriptionRefusee(m.getCode() + " est complet");
    }

    // délai simulé entre « il reste une place » et « je la retire »
    if (delaiVerificationMs > 0) {
        try {
            Thread.sleep(delaiVerificationMs);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    // R3 : une inscription retire une place (« je la retire »)
    mesInscriptions.add(m);
    m.setPlaces(m.getPlaces() - 1);
}
```

### L'expérience

1. En administrateur, nous créons un module de test avec **1 place** (M299 « Test de charge », GI, semestre 3).
   Pour enchaîner les essais sans redémarrer, nous créons un module neuf par essai (M281, M282, …).
2. Tomcat démarré, nous lançons `outils.Rafale` (clic droit, **Run As → Java Application**), avec le code du
   module en argument. Le programme connecte Salma, Youssef et Hajar, met le module dans chaque panier, puis
   envoie **les trois validations en même temps**. Nous avons vérifié que les trois requêtes se chevauchent bien :
   elles partent à 1 ms d'écart et durent chacune environ 215 ms.
3. Nous relevons les places restantes et le nombre d'inscrits sur `/admin/inscrits?code=…`.
4. Trois essais avec `delaiVerificationMs = 0`, trois avec `200` (Tomcat redémarré après le changement de
   `web.xml`), puis trois avec `200` et la correction `synchronized`.

| Délai | Correction | Essai | Places restantes du module | Inscrits au module |
|---|---|---|---|---|
| 0 ms | non | 1 | 0 | 1 |
| 0 ms | non | 2 | 0 | 1 |
| 0 ms | non | 3 | 0 | 1 |
| 200 ms | non | 1 | **−2** | **3** |
| 200 ms | non | 2 | **−2** | **3** |
| 200 ms | non | 3 | **−1** | **3** |
| 200 ms | oui | 1 | 0 | 1 |
| 200 ms | oui | 2 | 0 | 1 |
| 200 ms | oui | 3 | 0 | 1 |

| 200 ms sans correction : 3 inscrits pour 1 place | 200 ms avec correction : 1 inscrit, 0 place |
|---|---|
| ![](captures/tp1/50_rafale_200ms_sans_correction.png) | ![](captures/tp1/50_rafale_200ms_avec_correction.png) |

Sans correction, l'essai 3 donne −1 place et non −2, alors qu'il y a bien 3 inscrits : c'est une **mise à jour
perdue**. L'instruction `m.setPlaces(m.getPlaces() - 1)` n'est pas atomique : deux threads ont lu la même valeur
avant que l'un d'eux n'écrive, et une décrémentation a été écrasée. La course produit donc deux défauts :
trop d'inscrits, et un compteur de places faux.

**Ordre des messages au démarrage, puis à l'arrêt de Tomcat**

![Démarrage avec le délai de 200 ms](captures/tp1/72_console_demarrage_delai_200.png)

![Arrêt puis redémarrage de l'application](captures/tp1/71_console_arret_redemarrage.png)

```
>>> PanierServlet.destroy()                                          ← arrêt
>>> Inscript'ENSA arretee : 1 inscription(s) pendant l'execution
>>> Inscript'ENSA demarree : 6 modules (delaiVerificationMs = 0)     ← démarrage
>>> PanierServlet.init()
```

### Questions

**Q5.1 — Pourquoi la course n'apparaît-elle presque jamais à 0 ms ? Le défaut existe-t-il quand même ?**

À 0 ms, l'intervalle entre « il reste une place » et « je la retire » ne dure que quelques nanosecondes. Pour que
la course se produise, un autre thread devrait faire son test **exactement** pendant cet intervalle, ce qui est
très improbable : les trois requêtes n'arrivent jamais exactement au même instant (1 inscrit à chaque essai).
Mais **le défaut existe quand même**, car ces deux étapes ne sont pas indivisibles. Avec plus de charge (1500
étudiants), une vraie base de données plus lente, ou un changement de contexte du système au mauvais moment,
la fenêtre s'élargit et la course se produit. Le délai de 200 ms ne crée pas le défaut : il le rend visible.

**Q5.2 — `synchronized` sur toute la méthode `inscrire`, ou un bloc `synchronized (module)` : lequel laisse passer le plus d'inscriptions par seconde, avec 1500 étudiants et six modules ? Pourquoi ?**

Le **bloc `synchronized (module)`**. `synchronized` sur la méthode verrouille l'objet `Donnees` entier : une
seule inscription à la fois dans toute l'application, même pour des modules différents ; avec 200 ms de
vérification, cela fait au plus 5 inscriptions par seconde pour tout le monde. Avec un verrou **par module**,
des inscriptions à des modules différents avancent en parallèle (jusqu'à six à la fois avec six modules) ;
seules celles qui visent le même module s'attendent. Il faut alors que les structures partagées par tous les
modules (la table des inscriptions) soient elles aussi sûres en concurrence (`ConcurrentHashMap`, listes
synchronisées).

**Q5.3 — Un collègue ajoute à `PanierServlet` un attribut `private String cneCourant;`, rempli au début de `doPost` et lu dans la validation. Que peut-il arriver pendant la rafale ?**

Tomcat ne crée **qu'une seule instance** de `PanierServlet`, partagée par tous les threads. Pendant la rafale,
la requête de Salma écrit `cneCourant = D130000101`, puis celle de Youssef l'écrase avec `D130000103` avant que
la validation de Salma ne le relise : **Salma valide son panier au nom de Youssef**. Les inscriptions sont faites
au mauvais nom, et un étudiant agit sur le dossier d'un autre (contraire à R6). Les données propres à une requête
doivent rester dans des variables locales, dans la requête ou dans la session, jamais dans des attributs
d'instance d'une servlet.

**Q5.4 — L'application tourne sur deux Tomcat derrière un répartiteur de charge. `synchronized` protège-t-il encore la dernière place ? Qui devra le faire ?**

**Non.** `synchronized` est un verrou qui n'existe **que dans une JVM**. Chaque Tomcat a sa propre JVM, ses
propres verrous et même sa propre copie des données en mémoire : deux étudiants servis par deux Tomcat différents
ne se bloquent pas. La protection doit être assurée par la ressource **partagée**, la **base de données**, avec
des transactions et un verrou, ou une mise à jour conditionnelle
(`UPDATE module SET places = places - 1 WHERE code = ? AND places > 0`, en vérifiant le nombre de lignes
modifiées). C'est l'objet des TP 2 (MySQL) et 3 (transactions).

**Q5.5 — Expliquez l'ordre observé entre le listener et `init()` au démarrage, puis entre `destroy()` et le listener à l'arrêt. Sans `loadOnStartup`, quand `init()` serait-elle appelée ?**

- **Au démarrage**, `contextInitialized` est appelé **avant** `PanierServlet.init()`. Le conteneur prévient
  d'abord les listeners que l'application démarre, pour qu'ils préparent ce dont les servlets auront besoin (ici
  l'attribut `donnees`), puis il crée les servlets `loadOnStartup`.
- **À l'arrêt**, `PanierServlet.destroy()` est appelé **avant** `contextDestroyed`. L'ordre est inversé : les
  servlets sont arrêtées d'abord, pendant qu'elles peuvent encore utiliser le contexte, puis les listeners sont
  prévenus que l'application est détruite.
- **Sans `loadOnStartup`**, `init()` serait appelée **à la première requête** vers `/etudiant/panier`
  (initialisation paresseuse) : ce premier utilisateur attendrait un peu plus longtemps.

**Point de contrôle validé :** l'année universitaire et le délai viennent de `web.xml`, pas du code ; le tableau
de la rafale est rempli, sans et avec correction ; avec la correction et 200 ms, le module a exactement 1 inscrit
et 0 place ; l'ordre des messages de démarrage et d'arrêt est noté et expliqué.

---

## Les URL de la version 1 et questions de synthèse

| URL (après `/inscript`) | Méthodes | Servlet | Accès |
|---|---|---|---|
| `/modules`, `/modules/M231` | GET | `ModulesServlet` | tous |
| `/recherche?q=...` | GET | `RechercheServlet` | tous |
| `/connexion` | GET, POST | `ConnexionServlet` | tous |
| `/deconnexion` | POST | `DeconnexionServlet` | connecté |
| `/etudiant/dossier` | GET | `DossierServlet` | étudiant |
| `/etudiant/panier` | GET, POST | `PanierServlet` | étudiant |
| `/admin/inscrits`, `?code=M231` | GET | `InscritsServlet` | admin |
| `/admin/maintenance` | POST | `MaintenanceServlet` | admin |
| `/admin/modules/nouveau` | GET, POST | `NouveauModuleServlet` | admin |
| `/rapport` | GET | `RapportServlet` | admin (dispatcher FORWARD) |
| `/fragments/entete`, `/fragments/pied` | inclus | `EnteteServlet`, `PiedServlet` | aucun accès direct (404) |

**S1 — Classez ce que vous avez rangé dans la requête, dans la session et dans le contexte pendant ce TP. Pour chaque chose, pourquoi cette portée-là ?**

| Portée | Ce que nous y avons rangé | Pourquoi cette portée |
|---|---|---|
| **Requête** | `titre` (pour l'en-tête), `message` de la recherche, attributs `jakarta.servlet.forward/include.*` posés par Tomcat | Ils ne servent qu'à produire **une** réponse : ils doivent survivre à un `include` ou un `forward`, mais pas au-delà. Une redirection les perd (E3 de la situation 2), ce qui est voulu. |
| **Session** | `cne`, `role`, `panier`, `flash` | Ils concernent **un seul utilisateur** et doivent durer **plusieurs requêtes** : l'identité après la connexion, le panier rempli sur plusieurs pages, le message à afficher **après** la redirection du Post/Redirect/Get. |
| **Contexte** | `donnees`, `connectes` (`AtomicInteger`), `maintenance`, et les `context-param` (`anneeUniversitaire`, `delaiVerificationMs`) | Ils sont **partagés par tous les utilisateurs** et durent toute la vie de l'application. Comme plusieurs threads y accèdent en même temps, ils doivent être sûrs en concurrence (situation 5). |

**S2 — Combien de fois avez-vous écrit `out.println("<…` ? Quelle partie de ce code aimeriez-vous sortir des servlets ?**

Plus d'une centaine de fois, réparties dans une dizaine de servlets (catalogue, fiche, recherche, connexion,
dossier, panier, administration, formulaire, en-tête, pied). Même avec `Page`, chaque servlet mélange deux
métiers : décider quoi afficher (lire la requête, appeler `Donnees`, choisir la réponse) et écrire le HTML
caractère par caractère, avec ses guillemets à échapper et `Html.echapper()` à ne jamais oublier. C'est
**toute la présentation** que nous aimerions sortir des servlets : le HTML dans des pages à part, où l'on écrit
du HTML normal avec des emplacements pour les données. La servlet ne garderait que le rôle de contrôleur. C'est
exactement ce que font les JSP et le modèle MVC du TP 2.

**S3 — Les données disparaissent à chaque redémarrage. Qu'est-ce qui devra changer, et qu'est-ce qui ne changera pas, quand elles passeront dans MySQL au TP 2 ?**

- **Ce qui change** : la classe `Donnees`, qui ne garde plus les modules dans une `Map` mais les lit et les écrit
  dans la base, à travers un DAO ; une configuration de la connexion (URL, utilisateur, mot de passe) dans
  `web.xml` ; le pilote JDBC dans `WEB-INF/lib` ; la protection de la dernière place, qui passe de
  `synchronized` (une seule JVM) à la base elle-même (un `UPDATE` conditionnel) ; la gestion des erreurs
  d'accès aux données.
- **Ce qui ne change pas** : les URL, les servlets et leur logique de contrôle, les filtres, les listeners, la
  session, le panier, le cookie et les règles R1 à R6 avec leurs messages. Comme toutes les servlets passent par
  `Donnees`, elles ne voient pas d'où viennent les modules.

---

## Rendu du TP 1

**Obligatoire**

- [x] Catalogue `/modules` et détail `/modules/M231` dans une seule servlet, erreurs 404 explicites, ligne de contrôle
- [x] En-tête et pied communs par include, fragments inaccessibles directement ; recherche par forward et sendRedirect
- [x] Connexion avec `changeSessionId()`, déconnexion en POST, dossier, panier en session, validation en Post/Redirect/Get avec message flash
- [x] Cookie `derniereFiliere`, compteur d'étudiants connectés par un listener
- [x] Quatre filtres déclarés dans `web.xml`, dans l'ordre ; `/rapport` corrigé par les dispatchers
- [x] Pages d'administration, maintenance, création de module contrôlée champ par champ
- [x] `context-param` lus au démarrage ; course sur la dernière place mesurée, puis corrigée
- [x] `reponses/tp1.md` : les tableaux d'observation et les réponses des cinq situations ; `LISEZMOI.md` à jour ; étiquette `tp1`

---

## Conclusion

Ce TP nous a permis de construire une application web complète avec la seule API Servlet, et surtout de
comprendre ce que fait réellement Tomcat :

- **une servlet, plusieurs URL** : le découpage `servletPath` / `pathInfo` / `queryString`, et le 405 fourni par
  `HttpServlet` ;
- **include, forward et sendRedirect** : qui envoie la requête, ce que devient la réponse, et pourquoi un fragment
  ne peut pas changer le statut ;
- **session et cookie** : `changeSessionId()` contre la fixation de session, `invalidate()` pour ne rien hériter
  du compte précédent, et le Post/Redirect/Get qui empêche F5 de revalider ;
- **les filtres** : l'ordre de la chaîne, le rôle de `chain.doFilter`, et les dispatchers sans lesquels un
  forward contourne la sécurité ;
- **la concurrence** : une seule instance de servlet pour tous les threads, et une course sur la dernière place
  que nous avons provoquée, mesurée (3 inscrits pour 1 place), puis corrigée avec `synchronized`.

La limite de cette version est connue : les données sont perdues à chaque redémarrage, et `synchronized` ne
protège qu'une seule JVM. Le TP 2 place les modules dans MySQL et sépare la présentation dans des vues JSP.
