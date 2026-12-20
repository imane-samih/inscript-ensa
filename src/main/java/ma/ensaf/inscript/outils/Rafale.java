package ma.ensaf.inscript.outils;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La dernière place : trois étudiants de GI valident leur panier AU MÊME MOMENT.
 * À lancer comme un programme Java ordinaire (clic droit > Run As > Java Application),
 * pendant que le serveur tourne. Argument facultatif : le code du module (M299 par défaut).
 * TP 3 : affiche aussi le code HTTP de chaque validation et le message flash reçu par chaque étudiant.
 * TP 4 : plus de page /connexion ; chaque requête porte les identifiants Basic de l'étudiant (en-tête Authorization).
 */
public class Rafale {

    private static final String BASE = "http://localhost:8080/inscript";

    public static void main(String[] args) throws Exception {
        String code = args.length > 0 ? args[0] : "M299";
        String[][] comptes = {
                {"D130000101", "salma2026"}, {"D130000103", "youssef2026"}, {"D130000104", "hajar2026"}};

        // 1. Chaque étudiant a son propre client, donc ses propres cookies (sa session)
        List<HttpClient> clients = new ArrayList<>();
        List<String> identifiants = new ArrayList<>();
        for (String[] compte : comptes) {
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
            String basic = basic(compte);
            envoyer(client, basic, "/etudiant/panier", "action=ajouter&code=" + code);
            clients.add(client);
            identifiants.add(basic);
        }

        // 2. Les trois validations partent ensemble, sans attendre les réponses
        List<CompletableFuture<HttpResponse<String>>> envois = new ArrayList<>();
        for (int i = 0; i < clients.size(); i++) {
            envois.add(clients.get(i).sendAsync(requete(identifiants.get(i), "/etudiant/panier", "action=valider"),
                    HttpResponse.BodyHandlers.ofString()));
        }

        // 3. Le code HTTP de chaque validation (302 : redirection vers le dossier ; 500 : erreur serveur),
        //    puis le message flash que chaque étudiant lit dans son dossier
        Pattern flash = Pattern.compile("<p style=\"font-weight:bold[^>]*>(.*?)</p>", Pattern.DOTALL);
        for (int i = 0; i < clients.size(); i++) {
            HttpResponse<String> reponse = envois.get(i).join();
            String dossier = clients.get(i).send(
                    HttpRequest.newBuilder(URI.create(BASE + "/etudiant/dossier"))
                            .header("Authorization", identifiants.get(i)).GET().build(),
                    HttpResponse.BodyHandlers.ofString()).body();
            Matcher m = flash.matcher(dossier);
            System.out.println(comptes[i][0] + " : HTTP " + reponse.statusCode() + " -> "
                    + (m.find() ? m.group(1).replace("&#039;", "'").trim() : "(pas de message)"));
        }
        System.out.println("Les trois validations sont terminées. Regardez " + BASE + "/modules/" + code
                + " et " + BASE + "/admin/inscrits?code=" + code);
    }

    /** L'en-tête Basic : « Basic » suivi de « cne:motDePasse » en Base64. */
    private static String basic(String[] compte) {
        return "Basic " + Base64.getEncoder()
                .encodeToString((compte[0] + ":" + compte[1]).getBytes(StandardCharsets.UTF_8));
    }

    private static void envoyer(HttpClient client, String basic, String chemin, String corps) throws Exception {
        client.send(requete(basic, chemin, corps), HttpResponse.BodyHandlers.discarding());
    }

    private static HttpRequest requete(String basic, String chemin, String corps) {
        return HttpRequest.newBuilder(URI.create(BASE + chemin))
                .header("Authorization", basic)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(corps))
                .build();
    }
}
