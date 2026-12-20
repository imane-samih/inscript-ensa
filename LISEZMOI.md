# Inscript'ENSA

Plateforme d'inscription aux modules de l'ENSA Fès. Projet du module **M231 · Technologie Jakarta EE et
frameworks avancés**, année universitaire 2026-2027.

**Groupe :** Samih Imane · Lakhdim Fatima Zahra · Faiz Mohammed

| Version | TP | Contenu | État |
|---|---|---|---|
| v1 | TP 1 | Servlets, filtres, listeners, données en mémoire | ✅ terminée ([réponses](reponses/tp1.md)) |
| v2 | TP 2 | JSP, MVC, JDBC, modules dans MySQL | 🚧 en cours |

## Lancer la version

**Prérequis :** JDK 21 ou plus, Eclipse IDE for Enterprise Java and Web Developers, Apache Tomcat 11.

1. Dans Eclipse : **File → Import → Existing Projects into Workspace**, puis choisir ce dossier.
2. Vérifier que le projet cible le runtime **Apache Tomcat v11.0** (clic droit sur le projet → Properties →
   Targeted Runtimes).
3. Clic droit sur le projet → **Run As → Run on Server** → Tomcat v11.0.
4. La console doit afficher :
   ```
   >>> Inscript'ENSA demarree : 6 modules (delaiVerificationMs = 0)
   >>> PanierServlet.init()
   ```
5. Ouvrir **http://localhost:8080/inscript/**.

> Les données sont en mémoire : chaque redémarrage de Tomcat revient aux données de départ.

## Comptes de test

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `D130000101` | `salma2026` | Salma Alaoui, étudiante GI |
| `D130000102` | `ahmed2026` | Ahmed Bennani, étudiant GM (permet de tester R1) |
| `D130000103` | `youssef2026` | Youssef El Idrissi, étudiant GI |
| `D130000104` | `hajar2026` | Hajar Tazi, étudiante GI |
| `admin` | `admin2026` | Administrateur |

M233 est complet dès le départ (pour tester R3).

## Plan des URL (v1)

| URL | Méthodes | Accès |
|---|---|---|
| `/modules`, `/modules/M231` | GET | tous |
| `/recherche?q=...` | GET | tous |
| `/connexion` ; `/deconnexion` | GET, POST ; POST seul | tous |
| `/etudiant/dossier` | GET | étudiant |
| `/etudiant/panier` | GET, POST | étudiant |
| `/admin/inscrits` | GET | admin |
| `/admin/maintenance` | POST | admin |
| `/admin/modules/nouveau` | GET, POST | admin |

## Ce qui fonctionne (TP 1)

- Catalogue par filière et détail d'un module dans une seule servlet ; 404 explicites ; ligne de contrôle.
- En-tête et pied communs par `include` (`Page.debut` / `Page.fin`) ; fragments inaccessibles directement.
- Recherche : `sendRedirect` (vide), `forward` (un résultat), message par attribut (aucun), liste (plusieurs).
- Connexion avec `changeSessionId()`, déconnexion en POST, panier en session, validation Post/Redirect/Get
  avec message flash ; règles R1, R2, R3 avec les messages imposés.
- Cookie `derniereFiliere` (30 jours, HttpOnly) ; compteur d'étudiants connectés (`PresenceListener`).
- Quatre filtres déclarés dans `web.xml` (Journal, Maintenance, Auth, Admin) ; `/rapport` protégé par les
  dispatchers REQUEST et FORWARD.
- Administration : inscrits par module, maintenance (503), création de module contrôlée champ par champ.
- `context-param` lus au démarrage ; course sur la dernière place mesurée, puis corrigée par `synchronized`.

## Ce qui manque

- Extensions facultatives du TP 1 : `/catalogue.csv`, pages d'erreur personnalisées, retrait d'une
  inscription depuis le dossier.

## Organisation du dépôt

```
src/main/java/ma/ensaf/inscript/
    model/    Module, Etudiant, Donnees, InscriptionRefusee
    web/      servlets, Page, Html, listeners
    filtre/   JournalFilter, MaintenanceFilter, AuthFilter, AdminFilter
    outils/   Rafale (test de concurrence)
src/main/webapp/WEB-INF/web.xml
reponses/tp1.md            réponses et observations du TP 1
reponses/captures/tp1/     captures d'écran du TP 1
```
