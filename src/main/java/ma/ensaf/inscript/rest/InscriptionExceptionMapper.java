package ma.ensaf.inscript.rest;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import ma.ensaf.inscript.service.InscriptionException;

/** Tout refus métier (R1 à R4) sortant d'une ressource devient 409 Conflict, avec {"erreur": message}. */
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
