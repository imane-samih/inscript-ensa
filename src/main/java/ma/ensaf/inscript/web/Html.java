package ma.ensaf.inscript.web;

/**
 * Échappe les caractères spéciaux HTML. Toute donnée qui vient de l'utilisateur (ou de la base)
 * passe par echapper() avant d'être écrite dans une page : sinon, faille XSS (séance 1).
 */
public final class Html {

    private Html() {
    }

    public static String echapper(Object valeur) {
        if (valeur == null) {
            return "";
        }
        return valeur.toString()
                .replace("&", "&amp;")      // en premier, sinon on échappe deux fois
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
