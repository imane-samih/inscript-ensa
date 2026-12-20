package ma.ensaf.inscript.rest;

import java.util.List;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

import ma.ensaf.inscript.service.InscriptionService;

/** /api/etudiants : les deux rôles passent la contrainte de web.xml ; R6 est vérifiée ici. */
@Path("/etudiants")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class EtudiantResource {

    @Inject
    private InscriptionService service;

    @Context
    private SecurityContext securite;

    /** GET /api/etudiants/{cne}/inscriptions : 200 ; 403 (R6) ; 404 si le CNE n'existe pas. */
    @GET
    @Path("{cne}/inscriptions")
    public Response inscriptions(@PathParam("cne") String cne) {
        // R6 : l'étudiant lui-même, ou l'administrateur
        boolean luiMeme = securite.getUserPrincipal() != null && cne.equals(securite.getUserPrincipal().getName());
        if (!luiMeme && !securite.isUserInRole("admin")) {
            return ModuleResource.erreur(Response.Status.FORBIDDEN,
                    "Accès refusé : vous ne pouvez consulter que vos propres inscriptions");
        }
        if (service.etudiant(cne) == null) {
            return ModuleResource.erreur(Response.Status.NOT_FOUND, "Étudiant inconnu : " + cne);
        }
        List<InscriptionDto> dtos = service.inscriptionsDe(cne).stream().map(InscriptionDto::de).toList();
        return Response.ok(dtos).build();
    }
}
