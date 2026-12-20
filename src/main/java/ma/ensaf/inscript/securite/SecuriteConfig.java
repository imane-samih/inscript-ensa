package ma.ensaf.inscript.securite;

import jakarta.annotation.security.DeclareRoles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.authentication.mechanism.http.BasicAuthenticationMechanismDefinition;
import jakarta.security.enterprise.identitystore.InMemoryIdentityStoreDefinition;
import jakarta.security.enterprise.identitystore.InMemoryIdentityStoreDefinition.Credentials;

/**
 * Jakarta Security : le serveur authentifie.
 *  - le mécanisme Basic : le navigateur affiche sa propre fenêtre de connexion, curl envoie -u ;
 *  - les comptes, en mémoire : l'identifiant d'un étudiant est son CNE ; le groupe devient le rôle
 *    (GlassFish : activate-default-principal-to-role-mapping = true).
 */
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
