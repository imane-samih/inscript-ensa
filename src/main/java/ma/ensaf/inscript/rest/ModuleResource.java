package ma.ensaf.inscript.rest;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import ma.ensaf.inscript.dao.ModuleDao;
import ma.ensaf.inscript.model.Module;
import ma.ensaf.inscript.service.ControleModule;
import ma.ensaf.inscript.service.InscriptionService;

/**
 * /api/modules : lecture publique ; création et suppression réservées à l'admin (contrainte de web.xml).
 * Toutes les réponses sont en JSON, erreurs comprises.
 */
@Path("/modules")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class ModuleResource {

    @Inject
    private ModuleDao moduleDao;

    @Inject
    private InscriptionService service;

    @Context
    private UriInfo uriInfo;

    /** GET /api/modules?filiere=GI : 200 ; sans filière, tous les modules. */
    @GET
    public List<ModuleDto> lister(@QueryParam("filiere") String filiere) {
        List<Module> modules = (filiere == null || filiere.isBlank())
                ? moduleDao.findAll()
                : moduleDao.findByFiliere(filiere.trim());
        return modules.stream().map(ModuleDto::de).toList();
    }

    /** GET /api/modules/{code} : 200, ou 404 avec {"erreur": "Module inconnu : ..."}. */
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

    /** POST /api/modules : 201 + Location ; 400 (les contrôles du formulaire) ; 409 (code existant). */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response creer(ModuleDto dto) {
        if (dto == null) {
            return erreur(Response.Status.BAD_REQUEST, "Corps JSON attendu");
        }
        Map<String, String> erreurs = ControleModule.erreurs(dto.code(), dto.intitule(), dto.filiere(),
                dto.semestre(), dto.places());
        if (!erreurs.isEmpty()) {
            return erreur(Response.Status.BAD_REQUEST, String.join(" ; ", erreurs.values()));
        }
        if (moduleDao.findByCode(dto.code()) != null) {
            return erreur(Response.Status.CONFLICT, "Ce code existe déjà");
        }
        Module module = new Module(dto.code(), dto.intitule().trim(), dto.filiere(), dto.semestre(), dto.places());
        moduleDao.save(module);
        URI uri = uriInfo.getAbsolutePathBuilder().path(module.getCode()).build();
        return Response.created(uri).entity(ModuleDto.de(module)).build();
    }

    /** DELETE /api/modules/{code} : 204, 404 ; 409 si le module a des inscrits. */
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

    static Response erreur(Response.Status statut, String message) {
        return Response.status(statut).type(MediaType.APPLICATION_JSON).entity(new Erreur(message)).build();
    }
}
