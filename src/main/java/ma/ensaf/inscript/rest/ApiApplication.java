package ma.ensaf.inscript.rest;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Active Jakarta REST : toutes les ressources du paquetage répondent sous /inscript/api. Sans elle : 404. */
@ApplicationPath("/api")
public class ApiApplication extends Application {
}
