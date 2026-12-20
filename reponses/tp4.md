<div align="center">

# Inscript'ENSA — Compte rendu du TP 4

## API REST, Jakarta Faces et sécurité

**M231 · Technologie Jakarta EE et frameworks avancés**
École Nationale des Sciences Appliquées de Fès — Université Sidi Mohamed Ben Abdellah
Année universitaire 2026-2027

| Membres du groupe |
|:---:|
| Samih Imane |
| Lakhdim Fatima Zahra |
| Faiz Mohammed |

Enseignant : Nour Eddine Khender · Étiquette Git : `tp4` · Serveur : Eclipse GlassFish 8 + MySQL (XAMPP)

</div>

---

## Table des matières

- [Introduction](#introduction)
- [Point de départ](#point-de-départ)
- [Étape 1 — L'API en lecture](#étape-1--lapi-en-lecture)
- [Étape 2 — L'API en écriture](#étape-2--lapi-en-écriture)
- [Étape 3 — La page Jakarta Faces](#étape-3--la-page-jakarta-faces)
- [Étape 4 — La sécurité confiée au serveur](#étape-4--la-sécurité-confiée-au-serveur)
- [Étape 5 — La vérification complète](#étape-5--la-vérification-complète)
- [Questions](#questions)
- [Rendu du TP 4](#rendu-du-tp-4)
- [Conclusion](#conclusion)

---

## Introduction

La scolarité veut une application mobile : Inscript'ENSA doit s'ouvrir à d'autres clients que le navigateur.
La **version 4** ajoute trois choses à la version 3, sans aucune nouvelle dépendance Maven (l'API Jakarta EE 11
contient tout) :

- une **API REST** (Jakarta REST) sous `/inscript/api`, qui parle **JSON**, erreurs comprises, et répond avec les
  codes HTTP du cahier ;
- une page **Jakarta Faces**, `/etudiant/catalogue.xhtml`, qui filtre les modules par semestre **en AJAX** et
  inscrit l'étudiant connecté d'un clic ;
- la **sécurité confiée au serveur** (Jakarta Security) : mécanisme **Basic**, comptes déclarés dans une classe de
  configuration, rôles `admin` et `etudiant`. Nos filtres `AuthFilter` et `AdminFilter`, la page `/connexion` et
  la servlet de déconnexion disparaissent.

### Architecture de la version 4

Trois portes d'entrée mènent au même service métier, et le serveur contrôle l'accès à toutes :

```
                     Jakarta Security : mécanisme Basic, comptes, rôles admin et etudiant
                     contraintes de web.xml (URL + méthode HTTP → rôle)
                                         │
Navigateur ──────────► Servlets et JSP (pages de la v3) ────┐
Navigateur ──────────► Jakarta Faces (catalogue.xhtml) ─────┼──► InscriptionService (@Stateless)
curl, appli mobile ──► Jakarta REST (/api, JSON) ───────────┘     @RolesAllowed("admin") sur desinscrire
                                                                   │
                                                                   ▼
                                                     JPA (EclipseLink) ──► jdbc/inscript ──► MySQL
```

| Paquetage | Classes (nouvelles en gras) |
|---|---|
| `ma.ensaf.inscript.rest` | **`ApiApplication`**, **`ModuleResource`**, **`EtudiantResource`**, **`InscriptionResource`**, **`InscriptionExceptionMapper`**, **`AccesRefuseMapper`**, records **`ModuleDto`**, **`InscriptionDto`**, **`DemandeInscription`**, **`Erreur`** |
| `ma.ensaf.inscript.jsf` | **`Catalogue`** (`@Named @ViewScoped`) |
| `ma.ensaf.inscript.securite` | **`SecuriteConfig`**, **`IdentiteFilter`**, **`ErreurAccesServlet`** |
| `ma.ensaf.inscript.service` | `InscriptionService` (+ **`desinscrire`**), `InscriptionException`, **`ControleModule`** |
| `ma.ensaf.inscript.web` | les servlets de la v3, sans `ConnexionServlet` ni `DeconnexionServlet` |
| `ma.ensaf.inscript.filtre` | `JournalFilter`, `MaintenanceFilter` (sans `AuthFilter` ni `AdminFilter`) |

---

## Point de départ

Nous partons de notre version 3 (étiquette `tp3`) : entités JPA, `ModuleDaoJpa` injecté par CDI,
`InscriptionService` `@Stateless` avec ses transactions, déployé sur GlassFish 8 avec la ressource
`jdbc/inscript`. Avant chaque série d'essais, la base est remise dans son état de départ avec
[`sql/inscript_ensa_s4.sql`](../sql/inscript_ensa_s4.sql) puis [`sql/mots_de_passe_tp3.sql`](../sql/mots_de_passe_tp3.sql) :
six modules (M231 à 40 places, M233 complet), quatre étudiants, trois inscriptions (Youssef en M231 et M232,
Hajar en M233).

Le `pom.xml` passe en version `4.0` ; sa seule dépendance reste `jakarta.jakartaee-api` 11.0.0 en `provided`.

---

## Étape 1 — L'API en lecture

### `ApiApplication` : activer Jakarta REST

```java
/** Active Jakarta REST : toutes les ressources du paquetage répondent sous /inscript/api. Sans elle : 404. */
@ApplicationPath("/api")
public class ApiApplication extends Application {
}
```

### Des records pour le JSON, jamais les entités

```java
public record ModuleDto(String code, String intitule, String filiere, int semestre, int places, boolean complet) {

    public static ModuleDto de(Module m) {
        return new ModuleDto(m.getCode(), m.getIntitule(), m.getFiliere(), m.getSemestre(), m.getPlaces(),
                m.isComplet());
    }
}

public record InscriptionDto(String code, String intitule, int semestre, LocalDate date) { ... }
public record Erreur(String erreur) { }
```

Le DTO choisit exactement ce que l'API montre : ni la `version`, ni la liste des inscriptions, ni rien de
l'étudiant (la question Q1 montre pourquoi).

### `ModuleResource` : `GET /modules` et `GET /modules/{code}`

La ressource reçoit le DAO par `@Inject`. Une erreur se renvoie en JSON, avec le code HTTP voulu :

```java
@Path("/modules")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class ModuleResource {

    @Inject
    private ModuleDao moduleDao;

    @GET
    public List<ModuleDto> lister(@QueryParam("filiere") String filiere) {
        List<Module> modules = (filiere == null || filiere.isBlank())
                ? moduleDao.findAll()
                : moduleDao.findByFiliere(filiere.trim());
        return modules.stream().map(ModuleDto::de).toList();
    }

    @GET
    @Path("{code}")
    public ModuleDto lire(@PathParam("code") String code) {
        Module module = moduleDao.findByCode(code);
        if (module == null) {
            throw new NotFoundException(Response.status(Response.Status.NOT_FOUND)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(new Erreur("Module inconnu : " + code))
                    .build());
        }
        return ModuleDto.de(module);        // 200, converti en JSON
    }
    ...
}
```

### `EtudiantResource` : `GET /etudiants/{cne}/inscriptions`

Elle renvoie 404 « Étudiant inconnu : … » si le CNE n'existe pas ; le contrôle R6 est ajouté à l'étape 4.

```java
if (service.etudiant(cne) == null) {
    return ModuleResource.erreur(Response.Status.NOT_FOUND, "Étudiant inconnu : " + cne);
}
List<InscriptionDto> dtos = service.inscriptionsDe(cne).stream().map(InscriptionDto::de).toList();
return Response.ok(dtos).build();
```

### ✅ Point de contrôle

```
C:\> curl -i http://localhost:8080/inscript/api/modules?filiere=GI
HTTP/1.1 200 OK
Content-Type: application/json

[{"code":"M231","complet":false,"filiere":"GI","intitule":"Technologie Jakarta EE et frameworks avancés","places":40,"semestre":3},
 {"code":"M232","complet":false,"filiere":"GI","intitule":"Bases de données avancées et NoSQL","places":35,"semestre":3},
 {"code":"M233","complet":true,"filiere":"GI","intitule":"Réseaux et sécurité","places":0,"semestre":3},
 {"code":"M241","complet":false,"filiere":"GI","intitule":"Intelligence artificielle","places":30,"semestre":4}]

C:\> curl -i http://localhost:8080/inscript/api/modules/Z999
HTTP/1.1 404 Not Found
Content-Type: application/json

{"erreur":"Module inconnu : Z999"}
```

Le tableau commence exactement comme dans le cahier, et le module inconnu donne 404 avec son message en JSON.
Dans le journal, la liste est lue par JPA avec un paramètre : `bind => [GI]`.

---

## Étape 2 — L'API en écriture

### `POST /modules` : 201, 400 ou 409

Les cinq contrôles du formulaire « Nouveau module » sont maintenant dans une classe partagée,
`service.ControleModule`, utilisée **à la fois** par `NouveauModuleServlet` et par l'API : mêmes règles, mêmes
messages.

```java
@POST
@Consumes(MediaType.APPLICATION_JSON)
public Response creer(ModuleDto dto) {
    if (dto == null) {
        return erreur(Response.Status.BAD_REQUEST, "Corps JSON attendu");
    }
    Map<String, String> erreurs = ControleModule.erreurs(dto.code(), dto.intitule(), dto.filiere(),
            dto.semestre(), dto.places());
    if (!erreurs.isEmpty()) {
        return erreur(Response.Status.BAD_REQUEST, String.join(" ; ", erreurs.values()));    // 400
    }
    if (moduleDao.findByCode(dto.code()) != null) {
        return erreur(Response.Status.CONFLICT, "Ce code existe déjà");                       // 409
    }
    Module module = new Module(dto.code(), dto.intitule().trim(), dto.filiere(), dto.semestre(), dto.places());
    moduleDao.save(module);
    URI uri = uriInfo.getAbsolutePathBuilder().path(module.getCode()).build();               // @Context UriInfo
    return Response.created(uri).entity(ModuleDto.de(module)).build();                       // 201 + Location
}
```

### `DELETE /modules/{code}` : 204 ou 404

```java
@DELETE
@Path("{code}")
public Response supprimer(@PathParam("code") String code) {
    if (moduleDao.findByCode(code) == null) {
        return erreur(Response.Status.NOT_FOUND, "Module inconnu : " + code);
    }
    if (!service.inscritsA(code).isEmpty()) {
        return erreur(Response.Status.CONFLICT, code + " a des inscrits : suppression refusée");
    }
    moduleDao.delete(code);
    return Response.noContent().build();
}
```

Comme dans l'administration de la v2, un module qui a des inscrits n'est pas supprimé : la clé étrangère
d'`inscription` l'interdirait de toute façon. L'API répond alors 409.

### `InscriptionResource` et la nouvelle méthode `desinscrire`

`POST /inscriptions` reçoit le record `DemandeInscription(cne, code)` et appelle `service.inscrire` ;
`DELETE /inscriptions/{cne}/{code}` appelle la nouvelle méthode du service, qui supprime l'inscription et rend la
place dans **une seule transaction** :

```java
@RolesAllowed("admin")
public boolean desinscrire(String cne, String code) {
    List<Inscription> res = em.createQuery("SELECT i FROM Inscription i"
                    + " WHERE i.etudiant.cne = :cne AND i.module.code = :code", Inscription.class)
            .setParameter("cne", cne)
            .setParameter("code", code)
            .getResultList();
    if (res.isEmpty()) {
        return false;                                   // la ressource répond 404
    }
    Inscription inscription = res.get(0);
    Module module = inscription.getModule();
    em.remove(inscription);
    module.setPlaces(module.getPlaces() + 1);           // la place est rendue (UPDATE avec la version)
    return true;
}
```

```java
@POST
@Consumes(MediaType.APPLICATION_JSON)
public Response inscrire(DemandeInscription demande) {
    ...                                                        // contrôle R6 : étape 4
    service.inscrire(demande.cne(), demande.code());          // InscriptionException -> 409
    URI uri = uriInfo.getBaseUriBuilder().path("etudiants").path(demande.cne()).path("inscriptions").build();
    return Response.created(uri).entity(demande).build();     // 201, la demande en corps
}

@DELETE
@Path("{cne}/{code}")
public Response desinscrire(@PathParam("cne") String cne, @PathParam("code") String code) {
    if (!service.desinscrire(cne, code)) {                     // EJBAccessException -> 403
        return ModuleResource.erreur(Response.Status.NOT_FOUND, "Aucune inscription de " + cne + " à " + code);
    }
    return Response.noContent().build();
}
```

### `InscriptionExceptionMapper` : aucun `try/catch` dans les ressources

Tout refus métier (R1 à R4) qui sort d'une ressource est traduit en **409** par un seul `ExceptionMapper` :

```java
@Provider
public class InscriptionExceptionMapper implements ExceptionMapper<InscriptionException> {

    @Override
    public Response toResponse(InscriptionException e) {
        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_JSON)
                .entity(new Erreur(e.getMessage()))
                .build();
    }
}
```

`InscriptionException` porte toujours `@ApplicationException(rollback = true)` (TP 3) : elle sort du service
telle quelle, et la transaction est annulée.

### ✅ Point de contrôle

| Appel | Code obtenu | Corps |
|---|---|---|
| Salma, `POST /inscriptions` `{"cne":"D130000101","code":"M233"}` | **409** | `{"erreur":"M233 est complet"}` |
| admin, création de M299 | **201** | `Location: http://localhost:8080/inscript/api/modules/M299` |
| la même création, répétée | **409** | `{"erreur":"Ce code existe déjà"}` |
| la même avec le code `m9` | **400** | `{"erreur":"Une lettre majuscule et trois chiffres (ex. M231)"}` |

Les quatre résultats sont ceux du cahier ; les commandes complètes sont à l'[étape 5](#étape-5--la-vérification-complète).
Le journal montre l'`INSERT` du module créé par l'API :

```
INSERT INTO module (CODE, FILIERE, INTITULE, PLACES, SEMESTRE, VERSION) VALUES (?, ?, ?, ?, ?, ?)
	bind => [M299, GI, Module de test API, 10, 4, 1]
```

---

## Étape 3 — La page Jakarta Faces

### `web.xml` : la `FacesServlet`

```xml
<context-param>
    <param-name>jakarta.faces.PROJECT_STAGE</param-name>
    <param-value>Development</param-value>
</context-param>

<servlet>
    <servlet-name>FacesServlet</servlet-name>
    <servlet-class>jakarta.faces.webapp.FacesServlet</servlet-class>
    <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
    <servlet-name>FacesServlet</servlet-name>
    <url-pattern>*.xhtml</url-pattern>
</servlet-mapping>
```

### Le bean `jsf.Catalogue`

Un bean `@Named @ViewScoped`, donc `Serializable`. Il connaît l'étudiant connecté par le `SecurityContext` de
Jakarta Security, garde le semestre choisi, fournit les modules de sa filière pour ce semestre, et inscrit
d'un clic :

```java
@Named
@ViewScoped
public class Catalogue implements Serializable {

    @Inject private SecurityContext securite;
    @Inject private InscriptionService service;
    @Inject private ModuleDao moduleDao;

    private String cne;
    private String filiere;
    private List<Integer> semestres;
    private int semestre;

    @PostConstruct
    void init() {
        cne = securite.getCallerPrincipal().getName();          // l'appelant authentifié : son CNE
        Etudiant etudiant = service.etudiant(cne);
        filiere = etudiant.getFiliere();
        semestres = service.semestresDe(filiere);
        semestre = semestres.isEmpty() ? 0 : semestres.get(0);
    }

    public List<Module> getModules() {
        return moduleDao.findByFiliere(filiere).stream()
                .filter(m -> m.getSemestre() == semestre)
                .toList();
    }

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
    // getters, et setSemestre(int)
}
```

### La vue `src/main/webapp/etudiant/catalogue.xhtml`

```xml
<h:form id="catalogue">
    <h:outputLabel for="semestre" value="Semestre : "/>
    <!-- f:ajax : au changement, le formulaire n'envoie que le menu et ne réaffiche que le tableau -->
    <h:selectOneMenu id="semestre" value="#{catalogue.semestre}">
        <f:selectItems value="#{catalogue.semestres}" var="s" itemValue="#{s}" itemLabel="Semestre #{s}"/>
        <f:ajax render="modules"/>
    </h:selectOneMenu>

    <h:messages id="messages" globalOnly="true" .../>

    <h:dataTable id="modules" value="#{catalogue.modules}" var="m" border="1" cellpadding="4">
        <h:column><f:facet name="header">Code</f:facet>#{m.code}</h:column>
        <h:column><f:facet name="header">Intitulé</f:facet>#{m.intitule}</h:column>
        <h:column><f:facet name="header">Places</f:facet>#{m.complet ? 'Complet' : m.places}</h:column>
        <h:column>
            <f:facet name="header">Action</f:facet>
            <h:commandButton value="S'inscrire" action="#{catalogue.inscrire(m.code)}"/>
        </h:column>
    </h:dataTable>
</h:form>
```

### ✅ Point de contrôle

Connectés en Salma (D130000101, filière GI), la page s'ouvre sur le semestre 3 :

![La page Faces, semestre 3](captures/tp4/50_faces_salma_semestre3.png)

**Changer de semestre** met à jour le tableau **sans recharger la page**. Nous avons enregistré les requêtes
envoyées par le navigateur pendant le changement : une seule, une requête AJAX (XHR), et aucune navigation de la
page.

```
POST http://localhost:8080/inscript/etudiant/catalogue.xhtml    type : xhr    Faces-Request : partial/ajax
réponse : 200, Content-Type: text/xml (réponse partielle de Faces : seul le tableau « modules » est renvoyé)
navigations de la page pendant le changement : aucune
```

![Semestre 4 choisi : seul le tableau a changé](captures/tp4/51_faces_ajax_semestre4.png)

**« S'inscrire » sur M233** affiche « Inscription refusée : M233 est complet », et le semestre choisi
(semestre 3) **reste sélectionné** :

![Refus sur M233, le semestre 3 reste choisi](captures/tp4/52_faces_refus_m233.png)

**« S'inscrire » sur M231** affiche « Inscription enregistrée : M231 » ; le tableau montre aussitôt 39 places :

![Inscription à M231 depuis la page Faces](captures/tp4/53_faces_inscription_m231.png)

---

## Étape 4 — La sécurité confiée au serveur

### `securite.SecuriteConfig` : le mécanisme et les comptes

L'identifiant d'un étudiant est son CNE. Le groupe de chaque compte devient son rôle (sur GlassFish, l'option
`activate-default-principal-to-role-mapping` vaut `true`, nous l'avons vérifié avec `asadmin get`).

```java
@BasicAuthenticationMechanismDefinition(realmName = "Inscript'ENSA")
@InMemoryIdentityStoreDefinition({
        @Credentials(callerName = "admin", password = "admin2026", groups = "admin"),
        @Credentials(callerName = "D130000101", password = "salma2026", groups = "etudiant"),
        @Credentials(callerName = "D130000102", password = "ahmed2026", groups = "etudiant"),
        @Credentials(callerName = "D130000103", password = "youssef2026", groups = "etudiant"),
        @Credentials(callerName = "D130000104", password = "hajar2026", groups = "etudiant")
})
@DeclareRoles({"admin", "etudiant"})
@ApplicationScoped
public class SecuriteConfig {
}
```

### Les contraintes de `web.xml`

```xml
<!-- R5 : l'administration (et /rapport, qui y mène par un forward) réservée au rôle admin -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>administration</web-resource-name>
        <url-pattern>/admin/*</url-pattern>
        <url-pattern>/rapport</url-pattern>
    </web-resource-collection>
    <auth-constraint><role-name>admin</role-name></auth-constraint>
</security-constraint>

<!-- Les pages de l'étudiant (dossier, panier, semestre, catalogue Faces) -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>espace etudiant</web-resource-name>
        <url-pattern>/etudiant/*</url-pattern>
    </web-resource-collection>
    <auth-constraint><role-name>etudiant</role-name></auth-constraint>
</security-constraint>

<!-- API : créer et supprimer un module, pour l'admin ; la lecture (GET) reste publique -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>api modules en ecriture</web-resource-name>
        <url-pattern>/api/modules/*</url-pattern>
        <http-method>POST</http-method>
        <http-method>DELETE</http-method>
    </web-resource-collection>
    <auth-constraint><role-name>admin</role-name></auth-constraint>
</security-constraint>

<!-- API : s'inscrire, pour un étudiant -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>api inscriptions en ecriture</web-resource-name>
        <url-pattern>/api/inscriptions/*</url-pattern>
        <http-method>POST</http-method>
    </web-resource-collection>
    <auth-constraint><role-name>etudiant</role-name></auth-constraint>
</security-constraint>

<!-- API : les inscriptions d'un étudiant, pour les deux rôles (R6 vérifiée dans la ressource) -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>api etudiants</web-resource-name>
        <url-pattern>/api/etudiants/*</url-pattern>
    </web-resource-collection>
    <auth-constraint>
        <role-name>admin</role-name>
        <role-name>etudiant</role-name>
    </auth-constraint>
</security-constraint>

<security-role><role-name>admin</role-name></security-role>
<security-role><role-name>etudiant</role-name></security-role>
```

Le motif `/api/modules/*` couvre aussi `/api/modules` lui-même (règle des motifs de chemin des servlets) : la
création `POST /api/modules` est donc bien protégée.

Pour que **toutes** les erreurs de l'API soient en JSON, y compris les 401 et 403 que le serveur prononce
lui-même avant d'atteindre une ressource, `web.xml` déclare une page d'erreur pour ces deux codes. La servlet
`securite.ErreurAccesServlet` garde le code et l'en-tête `WWW-Authenticate`, et écrit
`{"erreur": "..."}` pour une adresse `/api/...`, ou une courte page HTML pour les autres pages :

```xml
<error-page>
    <error-code>401</error-code>
    <location>/erreur-acces</location>
</error-page>
<error-page>
    <error-code>403</error-code>
    <location>/erreur-acces</location>
</error-page>
```

### Les filtres et la page de connexion supprimés

`AuthFilter`, `AdminFilter`, `ConnexionServlet`, `DeconnexionServlet` et la vue `connexion.jsp` sont supprimés.
Après déploiement, `/inscript/connexion` et `/inscript/deconnexion` répondent **404**. Un petit filtre,
`IdentiteFilter`, déclaré sur `/etudiant/*`, recopie l'identité donnée par le serveur dans la session, pour que
nos pages et notre compteur de connectés (`PresenceListener`) continuent de fonctionner :

```java
public class IdentiteFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String cne = req.getRemoteUser();
        if (cne != null && req.isUserInRole("etudiant")) {
            HttpSession session = req.getSession();
            if (!cne.equals(session.getAttribute("cne"))) {
                if (session.getAttribute("panier") == null) {
                    session.setAttribute("panier", new ArrayList<String>());
                }
                session.setAttribute("cne", cne);           // PresenceListener : +1
            }
        }
        chain.doFilter(request, response);
    }
}
```

Dans l'en-tête, « Connexion » mène à `/etudiant/dossier` (le serveur demande alors les identifiants), et les
liens d'administration s'affichent si `request.isUserInRole("admin")` :

```jsp
<c:choose>
  <c:when test="${not empty sessionScope.cne}">
    <a href="<c:url value='/etudiant/dossier'/>">Mon dossier</a> |
    <a href="<c:url value='/etudiant/panier'/>">Mon panier</a> |
    <a href="<c:url value='/etudiant/catalogue.xhtml'/>">S'inscrire (Faces)</a> |
    Connecté(e) : <c:out value="${sessionScope.cne}"/>
  </c:when>
  <c:when test="${pageContext.request.isUserInRole('admin')}">
    <a href="<c:url value='/admin/inscrits'/>">Administration</a> |
    <a href="<c:url value='/admin/modules/nouveau'/>">Nouveau module</a> |
    Connecté : <c:out value="${pageContext.request.remoteUser}"/>
  </c:when>
  <c:otherwise>
    <a href="<c:url value='/etudiant/dossier'/>">Connexion</a>
  </c:otherwise>
</c:choose>
```

![Le dossier de Salma : l'en-tête montre l'étudiante connectée](captures/tp4/54_dossier_salma_entete.png)

### `@RolesAllowed` sur le service et `AccesRefuseMapper`

Sur `InscriptionService`, seule `desinscrire` porte `@RolesAllowed("admin")` (code à l'étape 2) ; les autres
méthodes restent ouvertes. Un appel refusé lève une `EJBAccessException`, traduite en 403 :

```java
@Provider
public class AccesRefuseMapper implements ExceptionMapper<EJBAccessException> {

    @Override
    public Response toResponse(EJBAccessException e) {
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(new Erreur("Accès refusé : action réservée à un administrateur"))
                .build();
    }
}
```

### R6 dans l'API

Avec `@Context SecurityContext securite`, les deux ressources concernées vérifient qui appelle :

```java
// EtudiantResource : l'étudiant lui-même, ou l'administrateur
boolean luiMeme = securite.getUserPrincipal() != null && cne.equals(securite.getUserPrincipal().getName());
if (!luiMeme && !securite.isUserInRole("admin")) {
    return ModuleResource.erreur(Response.Status.FORBIDDEN,
            "Accès refusé : vous ne pouvez consulter que vos propres inscriptions");
}

// InscriptionResource : un étudiant ne s'inscrit que lui-même
if (securite.getUserPrincipal() == null || !demande.cne().equals(securite.getUserPrincipal().getName())) {
    return ModuleResource.erreur(Response.Status.FORBIDDEN,
            "Accès refusé : un étudiant ne peut inscrire que lui-même");
}
```

### ✅ Point de contrôle

**`/inscript/admin/inscrits` dans une fenêtre privée** ouvre la fenêtre de connexion du navigateur (Microsoft
Edge, fenêtre InPrivate) :

![La fenêtre de connexion du navigateur](captures/tp4/59_fenetre_connexion_basic.jpg)

- **Annuler** : le serveur avait répondu **401** avec `WWW-Authenticate: Basic realm="Inscript'ENSA"` ; le
  navigateur affiche le corps de cette réponse :

  ![Annuler : 401](captures/tp4/55_admin_inscrits_annuler_401.png)

- **Salma** (D130000101 / salma2026) : **403**, elle est authentifiée mais n'a pas le rôle `admin` :

  ![Salma : 403](captures/tp4/56_admin_inscrits_salma_403.png)

- **admin** (admin / admin2026) : **200**, la page des inscrits, avec les liens d'administration dans l'en-tête :

  ![admin : la page](captures/tp4/57_admin_inscrits_admin.png)

**`GET /api/modules` reste public** : sans identifiants, `GET /api/modules/M231` répond 200. Seules les méthodes
`POST` et `DELETE` sont protégées, et le journal de GlassFish le rappelle au déploiement :

```
[WARNING] [org.glassfish.exousia.constraints.transformer.PatternBuilder]
  For the URL pattern /api/inscriptions/*, all but the following methods were uncovered: POST
[WARNING] [org.glassfish.exousia.constraints.transformer.PatternBuilder]
  For the URL pattern /api/modules/*, all but the following methods were uncovered: POST,DELETE
```

Enfin, comme l'annonce le cahier, le navigateur n'envoie les identifiants Basic qu'aux adresses protégées : sur
`/modules`, même après la connexion de l'admin, la page ne sait pas qu'il est connecté et l'en-tête affiche
« Connexion » (question Q4) :

![/modules après la connexion de l'admin : les identifiants ne sont pas envoyés](captures/tp4/58_modules_basic_non_envoye.png)

---

## Étape 5 — La vérification complète

Base remise dans son état de départ, nous avons exécuté les appels dans l'ordre du cahier, dans l'invite de
commandes de Windows. Le script complet est [`reponses/tp4_verification.bat`](tp4_verification.bat) et sa sortie
complète (en-têtes et corps) est [`reponses/tp4_verification_resultats.txt`](tp4_verification_resultats.txt).
Variables utilisées :

```
set API=http://localhost:8080/inscript/api
set NOUVEAU={\"code\":\"M299\",\"intitule\":\"Module de test API\",\"filiere\":\"GI\",\"semestre\":4,\"places\":10}
set M9={\"code\":\"m9\",\"intitule\":\"Module de test API\",\"filiere\":\"GI\",\"semestre\":4,\"places\":10}
```

| # | Commande | Attendu | Obtenu | Corps de la réponse |
|---|---|---|---|---|
| 1 | `curl -i %API%/modules?filiere=GI` | 200 | **200** ✅ | tableau JSON des 4 modules de GI |
| 2 | `curl -i %API%/modules/Z999` | 404 | **404** ✅ | `{"erreur":"Module inconnu : Z999"}` |
| 3 | `curl -i -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules` | 401 | **401** ✅ | `{"erreur":"Authentification requise"}` |
| 4 | `curl -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules` | 403 | **403** ✅ | `{"erreur":"Accès refusé : votre rôle ne permet pas cette action"}` |
| 5 | `curl -i -u admin:admin2026 -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules` | 201 | **201** ✅ | `Location: http://localhost:8080/inscript/api/modules/M299` et le module en JSON |
| 6 | la même commande, une seconde fois | 409 | **409** ✅ | `{"erreur":"Ce code existe déjà"}` |
| 7 | `curl -i -u admin:admin2026 -X POST -H "Content-Type: application/json" -d "%M9%" %API%/modules` | 400 | **400** ✅ | `{"erreur":"Une lettre majuscule et trois chiffres (ex. M231)"}` |
| 8 | `curl -i -u admin:admin2026 -X DELETE %API%/modules/M299` | 204 | **204** ✅ | (vide) |
| 9 | la même commande, une seconde fois | 404 | **404** ✅ | `{"erreur":"Module inconnu : M299"}` |
| 10 | `curl -i -u D130000103:youssef2026 %API%/etudiants/D130000103/inscriptions` | 200 | **200** ✅ | M231 et M232, du 2026-09-15 |
| 11 | `curl -i -u D130000101:salma2026 %API%/etudiants/D130000103/inscriptions` | 403 | **403** ✅ | `{"erreur":"Accès refusé : vous ne pouvez consulter que vos propres inscriptions"}` |
| 12 | `curl -i -u admin:admin2026 %API%/etudiants/XXX/inscriptions` | 404 | **404** ✅ | `{"erreur":"Étudiant inconnu : XXX"}` |
| 13 | `curl -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000101\",\"code\":\"M231\"}" %API%/inscriptions` | 201 | **201** ✅ | `{"cne":"D130000101","code":"M231"}` |
| 14 | `curl -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000103\",\"code\":\"M231\"}" %API%/inscriptions` | 403 | **403** ✅ | `{"erreur":"Accès refusé : un étudiant ne peut inscrire que lui-même"}` |
| 15 | `curl -i -X DELETE %API%/inscriptions/D130000101/M231` | 403 | **403** ✅ | `{"erreur":"Accès refusé : action réservée à un administrateur"}` |
| 16 | `curl -i -u admin:admin2026 -X DELETE %API%/inscriptions/D130000101/M231` | 204 | **204** ✅ | (vide) |
| 17 | la même commande, une seconde fois | 404 | **404** ✅ | `{"erreur":"Aucune inscription de D130000101 à M231"}` |

Ligne 13 : Salma n'était pas inscrite à M231 au départ, d'où 201 (et non 409).

![La sortie de la vérification complète](captures/tp4/60_verification_curl.png)

### ✅ Point de contrôle

Chaque ligne donne le code attendu, avec un corps JSON pour toutes les erreurs. Le journal de GlassFish confirme
ce que font les lignes 13 et 16 dans la base, chacune dans sa transaction :

```
-- ligne 13 : l'inscription de Salma (place retirée, avec le verrouillage optimiste du TP 3)
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [39, 1, M231, 0]
INSERT INTO inscription (date_inscription, etudiant_id, module_code) VALUES (?, ?, ?)
	bind => [2026-12-18, 1, M231]

-- ligne 16 : la désinscription (place rendue)
UPDATE module SET PLACES = ?, VERSION = ? WHERE ((CODE = ?) AND (VERSION = ?))
	bind => [40, 2, M231, 1]
DELETE FROM inscription WHERE (ID = ?)
```

Pour la ligne 15, aucune requête SQL n'apparaît : l'appel anonyme est arrêté par le conteneur EJB **avant**
d'entrer dans `desinscrire`.

---

## Questions

### Q1. Renvoyer l'entité `Module` au lieu de `ModuleDto`

Nous avons fait renvoyer l'entité par `GET /modules/{code}` (`public Module lire(...)` et `return module;`) :

```
C:\> curl -i http://localhost:8080/inscript/api/modules/M231
HTTP/1.1 500 Internal Server Error
...
jakarta.json.bind.JsonbException: Unable to serialize property 'inscriptions' from ma.ensaf.inscript.model.Module
  root cause: Unable to serialize property 'etudiant' from ma.ensaf.inscript.model.Inscription
  root cause: Unable to serialize property 'inscriptions' from ma.ensaf.inscript.model.Etudiant
  root cause: Recursive reference has been found in class class ma.ensaf.inscript.model.Inscription.
```

![Q1 : l'entité renvoyée donne une erreur 500](captures/tp4/61_q1_entite_500.png)

**Ce qui se passe** : l'API répond **500**, avec une page d'erreur HTML. **Pourquoi** : JSON-B convertit
**toutes** les propriétés de l'objet. Or nos entités sont reliées dans les deux sens (TP 3) : `Module.inscriptions`
contient des `Inscription`, chacune a son `etudiant`, qui a ses `inscriptions`, qui ont leur `module`… Le
convertisseur parcourt ce graphe, retrouve un objet déjà en cours d'écriture et s'arrête sur une **référence
récursive**. Pour écrire ce graphe, JPA doit en plus charger les associations paresseuses, une requête après
l'autre.

**Une autre raison de ne jamais exposer une entité** : l'entité contient tout ce qui est en base, et donc des
données qui ne doivent pas sortir. Ici, `Etudiant` a le champ `motDePasse` : une entité `Etudiant` renvoyée par
l'API publierait le mot de passe de l'étudiant. Elle exposerait aussi des détails techniques (la `version` du
verrouillage optimiste), et le format du JSON serait lié au schéma de la base : renommer une colonne casserait
l'application mobile. Le record, lui, est un **contrat** choisi : il ne change que si nous le décidons. Dans
l'autre sens, accepter une entité en entrée laisserait le client fixer des champs qu'il ne doit pas toucher
(par exemple les `places`).

### Q2. 401 ou 403 : pour chaque ligne qui en donne un

| Ligne | Code | Qui refuse | Pourquoi |
|---|---|---|---|
| 3 : `POST /modules` sans `-u` | **401** | le serveur (contrainte de `web.xml`) | L'adresse est protégée et l'appelant **n'est pas authentifié**. 401 veut dire « identifiez-vous » : la réponse porte `WWW-Authenticate: Basic realm="Inscript'ENSA"`, et un navigateur afficherait sa fenêtre de connexion. |
| 4 : `POST /modules` en Salma | **403** | le serveur (contrainte de `web.xml`) | Salma est **authentifiée** (identifiants corrects) mais son rôle `etudiant` n'est pas dans l'`auth-constraint` (`admin`). S'identifier de nouveau ne changerait rien : c'est un refus, pas une demande d'identification. |
| 11 : inscriptions de Youssef lues par Salma | **403** | notre ressource (R6) | La contrainte de `/api/etudiants/*` accepte les deux rôles, donc Salma passe. C'est `EtudiantResource` qui constate qu'elle n'est ni Youssef ni l'admin. Elle est authentifiée : 403. |
| 14 : Salma inscrit Youssef | **403** | notre ressource (R6) | Même raisonnement : Salma a le rôle `etudiant` exigé pour `POST /api/inscriptions/*`, mais le CNE de la demande n'est pas le sien. |
| 15 : `DELETE /inscriptions/...` sans `-u` | **403** | le conteneur EJB (`@RolesAllowed`) | Aucune contrainte de `web.xml` ne couvre cette adresse : la requête arrive, anonyme, jusqu'à la ressource. L'appel de `desinscrire` est refusé par le conteneur EJB (`EJBAccessException`), traduit en 403 par `AccesRefuseMapper`. Le conteneur EJB ne parle pas HTTP et ne peut pas demander d'identifiants : il refuse l'action. Un 401 avec `WWW-Authenticate` ne peut venir que du mécanisme d'authentification web, c'est-à-dire d'une contrainte de `web.xml`. |

En résumé : **401** = « je ne sais pas qui vous êtes » (le client peut réessayer avec des identifiants),
**403** = « je sais qui vous êtes (ou je refuse sans demander), et c'est non ».

### Q3. `DELETE /api/inscriptions/...` n'a aucune contrainte dans `web.xml`

**Qui le refuse à un anonyme ?** Le **conteneur EJB**, grâce à `@RolesAllowed("admin")` sur
`InscriptionService.desinscrire`. La requête traverse le web sans contrôle (la contrainte de
`/api/inscriptions/*` ne couvre que `POST`, et le journal l'avertit : « all but the following methods were
uncovered: POST »). Mais au moment où la ressource appelle le service, le conteneur compare l'appelant
(anonyme) aux rôles autorisés et lève une `EJBAccessException` **sans exécuter la méthode** : aucune requête SQL
n'apparaît dans le journal (ligne 15). `AccesRefuseMapper` la traduit en 403.

**Pourquoi vérifier R5 à deux endroits ?** Parce que les deux contrôles ne protègent pas la même chose :

- les contraintes de `web.xml` protègent des **adresses** : elles arrêtent la requête au plus tôt, avant tout
  code de l'application, et permettent au navigateur d'afficher la fenêtre de connexion (401). Mais elles ne
  couvrent que les URL et les méthodes HTTP auxquelles on a pensé : notre `DELETE` en est la preuve ;
- `@RolesAllowed` protège **l'action métier elle-même**, quel que soit le chemin pour y arriver : une servlet,
  une ressource REST, un bean Faces, une future autre porte d'entrée. Un oubli dans `web.xml` ne suffit plus pour
  désinscrire un étudiant.

C'est la **défense en profondeur** : si une barrière manque, l'autre tient encore.

### Q4. Se déconnecter avec Basic ; ce qu'un mécanisme « Form » changerait

**Avec Basic, il n'y a pas de vraie déconnexion.** Le serveur ne garde rien : le navigateur renvoie lui-même
l'en-tête `Authorization: Basic ...` (identifiant et mot de passe en Base64) à **chaque** requête vers une
adresse protégée, et il le garde **jusqu'à sa fermeture**. Invalider la session ne sert à rien : à la requête
suivante, les identifiants reviennent et l'utilisateur est de nouveau authentifié. C'est pourquoi nous avons
supprimé le bouton « Déconnexion » de l'en-tête. Pour se déconnecter, il faut **fermer le navigateur** (ou la
fenêtre privée) ; c'est aussi pour cela que le cahier conseille une fenêtre privée pour changer de compte. Basic
a une autre limite, vue à l'étape 4 : le navigateur n'envoie les identifiants qu'aux adresses protégées, donc
`/modules` ne sait pas qui est connecté.

**Avec un mécanisme « Form »** (`@FormAuthenticationMechanismDefinition`, ou mieux
`@CustomFormAuthenticationMechanismDefinition`) :

- **pour les pages** : la connexion se fait dans **une page de l'application**, à notre style, à la place de la
  fenêtre grise du navigateur ; l'identité est gardée **dans la session** côté serveur (le cookie `JSESSIONID`).
  La déconnexion redevient possible : un bouton qui appelle `request.logout()` et `session.invalidate()`. Comme
  l'identité est dans la session, **toutes** les pages, `/modules` compris, savent qui est connecté. Le mot de
  passe ne circule qu'une fois, au moment de la connexion ;
- **pour curl** : c'est moins pratique. `curl -u` ne suffit plus, car le serveur répond à une requête non
  authentifiée par la **page de connexion** (une redirection ou un 200 en HTML), pas par un 401. Il faut d'abord
  envoyer le formulaire (par exemple `-d "j_username=...&j_password=..."` vers `j_security_check`) en gardant le
  cookie de session (`-c` puis `-b`), puis rejouer ce cookie à chaque appel. Une API REST, appelée par des
  programmes, préfère un mécanisme **sans état** comme Basic (sur HTTPS) ou un jeton.

### Q5. `Catalogue` en `@RequestScoped`

Nous avons remplacé `@ViewScoped` par `@RequestScoped`, ajouté une ligne de journal dans `@PostConstruct`, puis
rejoué le même scénario avec Hajar (base remise à zéro à chaque fois) : ouvrir la page, choisir le semestre 4
(AJAX), cliquer « S'inscrire » sur M241.

| Portée | Instances de `Catalogue` créées (journal) | Résultat affiché |
|---|---|---|
| `@RequestScoped` | **3** (instances 1894105843, 1379640758, 614107427) | semestre 4 affiché, « Inscription enregistrée : M241 » |
| `@ViewScoped` | **1** (instance 1340396730) | semestre 4 affiché, « Inscription enregistrée : M241 » |

**Ce qui se passe.** Avec `@RequestScoped`, le bean vit **le temps d'une requête HTTP** : il est créé pour
l'affichage de la page, recréé pour la requête AJAX du menu, puis encore pour le clic. À chaque fois,
`@PostConstruct` repart de zéro : nouvelle lecture de l'étudiant et de ses semestres, et `semestre` revient à la
valeur par défaut (3). Le bean **ne garde plus rien** d'une requête à l'autre. Avec `@ViewScoped`, le bean vit
**aussi longtemps que la vue** : tant que l'étudiant reste sur la page, les requêtes AJAX et les clics
retrouvent la même instance, et le semestre choisi y est gardé.

**Pourquoi l'inscription a quand même réussi dans notre essai.** Le menu `h:selectOneMenu` est dans le **même**
`h:form` que les boutons : chaque clic renvoie aussi la valeur du menu (4). Faces la recopie dans le nouveau bean
pendant la phase *Update Model Values*, juste **avant** *Invoke Application* qui appelle `inscrire`. Le semestre
survit donc **grâce au formulaire**, pas grâce au bean. Ce fonctionnement reste fragile : pendant la phase
*Apply Request Values*, le tableau est décodé alors que le bean neuf est encore sur le semestre par défaut. Si
les lignes des deux semestres ne correspondaient pas, le clic pourrait être ignoré, ou viser une autre ligne. Il
suffit aussi que l'AJAX n'envoie qu'une partie du formulaire, ou que le menu soit dans un autre formulaire, pour
que le choix soit perdu. Nous gardons donc `@ViewScoped`, la portée faite pour une page qui dialogue avec le
serveur en plusieurs requêtes, et qui évite en plus de recréer le bean et de relire la base à chaque requête.

### Q6. Dans la page Faces : qui écrit le HTML, qui lit le formulaire, qui appelle le service ?

| | Page Faces (`catalogue.xhtml` + `Catalogue`) | Servlet + JSP (v2/v3, par exemple `DossierServlet` + `dossier.jsp`) |
|---|---|---|
| **Le contrôleur** | une seule servlet, fournie par Jakarta : la **`FacesServlet`** (sur `*.xhtml`) | **notre** servlet, une par page (`@WebServlet`) |
| **Qui écrit le HTML** | les **composants** de la vue : `h:dataTable` écrit le `<table>`, `h:selectOneMenu` le `<select>`, `h:commandButton` le `<input type="submit">`, `h:messages` la liste des messages. Faces ajoute lui-même les identifiants, l'état de la vue et le script AJAX. | **notre JSP** : nous écrivons le `<table>`, le `<form>` et les `<input>` à la main, avec EL et JSTL (`<c:forEach>`, `<c:out>`) |
| **Qui lit le formulaire** | **Faces** : il décode les paramètres de chaque composant, les **convertit** (le semestre devient un `int`), puis appelle **`setSemestre`** sur le bean (*Update Model Values*) | **notre servlet** : `request.getParameter(...)`, puis `Integer.parseInt` et ses `NumberFormatException` à traiter |
| **Qui appelle le service** | le **bean** : Faces appelle la méthode liée au bouton, `#{catalogue.inscrire(m.code)}`, qui appelle `service.inscrire` (*Invoke Application*) | **notre servlet**, dans `doPost` |
| **Après l'action** | Faces réaffiche **la même vue** avec l'état gardé (semestre choisi) et le `FacesMessage` ; en AJAX, il ne renvoie qu'un morceau (le tableau) | nous faisons nous-mêmes le `forward` vers la JSP, ou le `sendRedirect` (Post/Redirect/Get) avec un message flash en session |

Avec une servlet et sa JSP, **nous écrivons tout le chemin** : lire, convertir, appeler, choisir la vue,
transmettre les attributs, écrire le HTML. Avec Faces, nous ne décrivons que **la vue** (des composants liés au
bean par EL) et **le bean** (les données et les actions). La `FacesServlet` fait le reste, selon son cycle de vie
en six phases. En contrepartie, le HTML produit est moins maîtrisé.

---

## Rendu du TP 4

**Obligatoire**

- [x] L'API du tableau avec Jakarta REST : des records en entrée et en sortie (`ModuleDto`, `DemandeInscription`, `InscriptionDto`, `Erreur`), jamais une entité ; des erreurs en JSON, y compris les 401 et 403 du serveur
- [x] `InscriptionExceptionMapper` (409) et `AccesRefuseMapper` (403) ; aucune ressource ne rattrape les refus métier elle-même
- [x] La page Faces `/etudiant/catalogue.xhtml` : filtre en AJAX, inscription de l'étudiant connecté, `h:messages`
- [x] Jakarta Security : mécanisme Basic, l'admin et les quatre étudiants (identifiant = CNE), rôles `admin` et `etudiant`
- [x] Contraintes dans `web.xml` ; `AuthFilter`, `AdminFilter` et la page de connexion supprimés
- [x] `@RolesAllowed("admin")` sur `desinscrire` ; R6 vérifiée dans l'API
- [x] `reponses/tp4.md` : une commande curl par ligne du tableau de vérification, avec le code obtenu ; `LISEZMOI.md` à jour ; étiquette `tp4`

---

## Conclusion

La version 4 ouvre Inscript'ENSA à d'autres clients que le navigateur, sans toucher aux règles métier :

- **Jakarta REST** expose le même `InscriptionService` en JSON. Les records fixent le contrat de l'API (Q1), et
  deux `ExceptionMapper` traduisent les refus en codes HTTP sans aucun `try/catch` dans les ressources ;
- **Jakarta Faces** construit une page interactive avec très peu de code : la `FacesServlet` lit, convertit,
  appelle et réaffiche, et `f:ajax` met à jour le tableau seul. La portée `@ViewScoped` garde l'état de la page
  (Q5) ;
- **Jakarta Security** retire l'authentification de notre code : le serveur demande les identifiants, connaît les
  rôles et applique les contraintes de `web.xml`. `@RolesAllowed` protège en plus l'action métier, même là où une
  contrainte manque (Q3).

Les dix-sept appels de vérification donnent tous le code attendu, avec un corps JSON pour chaque erreur. Les
limites observées sont celles du mécanisme Basic (pas de déconnexion, identité inconnue sur les pages publiques,
Q4), et les comptes sont encore écrits en clair dans `SecuriteConfig`. Un `@DatabaseIdentityStoreDefinition`
avec des mots de passe hachés (extension proposée par le cahier) les placerait dans la base.
