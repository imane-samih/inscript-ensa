package ma.ensaf.inscript.rest;

import java.net.URI;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import ma.ensaf.inscript.service.InscriptionService;

/**
 * /api/inscriptions. Aucun try/catch : un refus métier (InscriptionException) devient 409 par
 * InscriptionExceptionMapper, un appel refusé par @RolesAllowed devient 403 par AccesRefuseMapper.
 */
@Path("/inscriptions")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class InscriptionResource {

    @Inject
    private InscriptionService service;

    @Context
    private SecurityContext securite;

    @Context
    private UriInfo uriInfo;

    /** POST /api/inscriptions : 201 avec la demande en corps ; 403 (R6) ; 409 (refus métier). */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response inscrire(DemandeInscription demande) {
        if (demande == null || demande.cne() == null || demande.code() == null) {
            return ModuleResource.erreur(Response.Status.BAD_REQUEST, "Corps JSON attendu : {\"cne\": ..., \"code\": ...}");
        }
        // R6 : un étudiant ne s'inscrit que lui-même
        if (securite.getUserPrincipal() == null || !demande.cne().equals(securite.getUserPrincipal().getName())) {
            return ModuleResource.erreur(Response.Status.FORBIDDEN,
                    "Accès refusé : un étudiant ne peut inscrire que lui-même");
        }
        service.inscrire(demande.cne(), demande.code());          // InscriptionException -> 409
        URI uri = uriInfo.getBaseUriBuilder().path("etudiants").path(demande.cne()).path("inscriptions").build();
        return Response.created(uri).entity(demande).build();
    }

    /** DELETE /api/inscriptions/{cne}/{code} : 204 ; 404 ; 403 si l'appelant n'est pas admin (@RolesAllowed). */
    @DELETE
    @Path("{cne}/{code}")
    public Response desinscrire(@PathParam("cne") String cne, @PathParam("code") String code) {
        if (!service.desinscrire(cne, code)) {                     // EJBAccessException -> 403
            return ModuleResource.erreur(Response.Status.NOT_FOUND,
                    "Aucune inscription de " + cne + " à " + code);
        }
        return Response.noContent().build();
    }
}
