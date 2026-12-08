package fr.citizen.annonce;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Configuration lue dans config/citizenannonce.json (modifiable à chaud avec /annonce recharger).
 */
public final class AnnonceConfig {

    /** Un style d'annonce : /annonce <type> <message>. */
    public static final class Style {
        /** Grand titre affiché au centre de l'écran et en tête du message du chat. */
        public String entete = "Annonce";
        /** Couleur du texte : GOLD, RED, AQUA, LIGHT_PURPLE, GREEN, YELLOW, WHITE… */
        public String couleur = "GOLD";
        /** Couleur de la barre du haut : PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE. */
        public String couleurBarre = "YELLOW";
        /** Son joué chez tous les joueurs ("" = aucun son). */
        public String son = "minecraft:block.bell.use";

        public Style() {
        }

        public Style(String entete, String couleur, String couleurBarre, String son) {
            this.entete = entete;
            this.couleur = couleur;
            this.couleurBarre = couleurBarre;
            this.son = son;
        }
    }

    /** Durée d'affichage d'une annonce, en secondes. */
    public int dureeSecondes = 10;
    /** Grand titre + sous-titre au centre de l'écran. */
    public boolean afficherTitre = true;
    /** Barre en haut de l'écran avec le message complet, qui se vide comme un compte à rebours. */
    public boolean afficherBarre = true;
    /** Message encadré dans le chat (garde une trace de l'annonce). */
    public boolean afficherChat = true;
    /** Ajoute « — pseudo » sous l'annonce dans le chat. */
    public boolean afficherAuteur = false;
    /** Au-delà de ce nombre de caractères, le sous-titre est raccourci (le message complet reste dans la barre et le chat). */
    public int longueurMaxSousTitre = 40;
    /** Autorise les codes couleur & dans les messages (&c rouge, &l gras…). */
    public boolean autoriserCodesCouleur = true;
    /** Style utilisé par /annonce <message> sans type. */
    public String typeParDefaut = "annonce";

    public Map<String, Style> types = defaultTypes();

    private static Map<String, Style> defaultTypes() {
        Map<String, Style> m = new LinkedHashMap<>();
        m.put("annonce", new Style("Annonce du Royaume", "GOLD", "YELLOW", "minecraft:block.bell.use"));
        m.put("alerte", new Style("Alerte", "RED", "RED", "minecraft:item.goat_horn.sound.0"));
        m.put("info", new Style("Information", "AQUA", "BLUE", "minecraft:block.note_block.pling"));
        m.put("evenement", new Style("Événement", "LIGHT_PURPLE", "PURPLE", "minecraft:ui.toast.challenge_complete"));
        return m;
    }

    // ---------------------------------------------------------------------------------------------

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static AnnonceConfig load(Path file) {
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    AnnonceConfig cfg = GSON.fromJson(reader, AnnonceConfig.class);
                    if (cfg != null) {
                        cfg.sanitize();
                        cfg.save(file);
                        return cfg;
                    }
                }
            }
        } catch (Exception e) {
            CitizenAnnonce.LOGGER.error("[CitizenAnnonce] Fichier {} illisible, valeurs par défaut utilisées : {}", file, e.getMessage());
            return new AnnonceConfig();
        }
        AnnonceConfig cfg = new AnnonceConfig();
        cfg.save(file);
        return cfg;
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            CitizenAnnonce.LOGGER.error("[CitizenAnnonce] Impossible d'écrire {} : {}", file, e.getMessage());
        }
    }

    private void sanitize() {
        if (dureeSecondes < 3) dureeSecondes = 3;
        if (dureeSecondes > 120) dureeSecondes = 120;
        if (longueurMaxSousTitre < 10) longueurMaxSousTitre = 10;
        if (types == null || types.isEmpty()) types = defaultTypes();
        Map<String, Style> clean = new LinkedHashMap<>();
        for (Map.Entry<String, Style> e : types.entrySet()) {
            if (e.getKey() == null || e.getKey().isBlank()) continue;
            Style s = e.getValue() == null ? new Style() : e.getValue();
            if (s.entete == null) s.entete = "Annonce";
            if (s.couleur == null) s.couleur = "GOLD";
            if (s.couleurBarre == null) s.couleurBarre = "YELLOW";
            if (s.son == null) s.son = "";
            clean.put(e.getKey().toLowerCase(Locale.ROOT).trim(), s);
        }
        types = clean;
        if (typeParDefaut == null || !types.containsKey(typeParDefaut.toLowerCase(Locale.ROOT))) {
            typeParDefaut = types.keySet().iterator().next();
        }
        typeParDefaut = typeParDefaut.toLowerCase(Locale.ROOT);
    }

    public Style style(String type) {
        Style s = type == null ? null : types.get(type.toLowerCase(Locale.ROOT));
        return s != null ? s : types.get(typeParDefaut);
    }
}
