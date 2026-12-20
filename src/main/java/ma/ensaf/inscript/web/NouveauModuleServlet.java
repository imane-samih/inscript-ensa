package ma.ensaf.inscript.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ma.ensaf.inscript.model.Donnees;
import ma.ensaf.inscript.model.Module;

/** Situation 4 : création d'un module (R5 : réservé à l'administrateur, via AdminFilter). */
@WebServlet("/admin/modules/nouveau")
public class NouveauModuleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String[] CHAMPS = {"code", "intitule", "filiere", "semestre", "places"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        afficherFormulaire(req, resp, new HashMap<>(), new HashMap<>());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Donnees donnees = (Donnees) getServletContext().getAttribute("donnees");

        // Valeurs saisies, gardées pour réafficher le formulaire en cas d'erreur.
        Map<String, String> valeurs = new HashMap<>();
        for (String champ : CHAMPS) {
            String v = req.getParameter(champ);
            valeurs.put(champ, v == null ? "" : v.trim());
        }
        Map<String, String> erreurs = new HashMap<>();

        String code = valeurs.get("code");
        if (!code.matches("[A-Z][0-9]{3}")) {
            erreurs.put("code", "Une lettre majuscule et trois chiffres (ex. M231)");
        } else if (donnees.module(code) != null) {
            erreurs.put("code", "Le module " + code + " existe déjà");
        }

        String intitule = valeurs.get("intitule");
        if (intitule.isEmpty()) {
            erreurs.put("intitule", "L'intitulé est obligatoire");
        }

        String filiere = valeurs.get("filiere");
        if (!donnees.filiereExiste(filiere)) {
            erreurs.put("filiere", "GI ou GM");
        }

        int semestre = entier(valeurs.get("semestre"));
        if (semestre < 1 || semestre > 10) {
            erreurs.put("semestre", "Un nombre de 1 à 10");
        }

        int places = entier(valeurs.get("places"));
        if (places < 0) {
            erreurs.put("places", "Un nombre positif ou nul");
        }

        if (!erreurs.isEmpty()) {
            // Formulaire en erreur : seul cas où un POST est réaffiché directement.
            afficherFormulaire(req, resp, valeurs, erreurs);
            return;
        }

        donnees.ajouterModule(new Module(code, intitule, filiere, semestre, places));
        resp.sendRedirect(req.getContextPath() + "/modules/" + code);
    }

    /** Entier lu dans le texte, ou -1 s'il n'en est pas un (donc toujours refusé). */
    private int entier(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void afficherFormulaire(HttpServletRequest req, HttpServletResponse resp,
            Map<String, String> valeurs, Map<String, String> erreurs) throws ServletException, IOException {

        PrintWriter out = Page.debut(req, resp, "Nouveau module");
        if (!erreurs.isEmpty()) {
            out.println("<p style='color:red;'>Le formulaire contient " + erreurs.size() + " erreur(s).</p>");
        }
        out.println("<form action='" + req.getContextPath() + "/admin/modules/nouveau' method='post'>");
        champ(out, "code", "Code", valeurs, erreurs);
        champ(out, "intitule", "Intitulé", valeurs, erreurs);
        champ(out, "filiere", "Filière (GI ou GM)", valeurs, erreurs);
        champ(out, "semestre", "Semestre", valeurs, erreurs);
        champ(out, "places", "Places", valeurs, erreurs);
        out.println("<p><input type='submit' value='Créer'></p>");
        out.println("</form>");
        Page.fin(req, resp);
    }

    private void champ(PrintWriter out, String nom, String libelle,
            Map<String, String> valeurs, Map<String, String> erreurs) {
        out.print("<p><label>" + libelle + " : <input type='text' name='" + nom + "' value='"
                + Html.echapper(valeurs.getOrDefault(nom, "")) + "'></label>");
        if (erreurs.containsKey(nom)) {
            out.print(" <span style='color:red;'>" + Html.echapper(erreurs.get(nom)) + "</span>");
        }
        out.println("</p>");
    }
}
