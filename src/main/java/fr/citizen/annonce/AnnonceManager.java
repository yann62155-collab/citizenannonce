package fr.citizen.annonce;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Diffusion des annonces : grand titre au centre, barre en haut de l'écran, message encadré dans le chat
 * et son. Tout passe par l'affichage vanilla : rien à installer chez les joueurs, compatible Xbox/Geyser.
 */
public final class AnnonceManager {
    private static final Path CONFIG_FILE = FMLPaths.CONFIGDIR.get().resolve("citizenannonce.json");
    private static final String LIGNE = "━━━━━━━━━━━━━━━━━━━━━━━━━━";

    private static AnnonceConfig config = new AnnonceConfig();
    private static ServerBossEvent bar;
    private static int ticksLeft;
    private static int totalTicks;

    private AnnonceManager() {
    }

    public static void start() {
        config = AnnonceConfig.load(CONFIG_FILE);
        CitizenAnnonce.LOGGER.info("[CitizenAnnonce] {} type(s) d'annonce chargé(s) : {}", config.types.size(), config.types.keySet());
    }

    public static void stop() {
        clearBar();
    }

    public static void reload() {
        config = AnnonceConfig.load(CONFIG_FILE);
    }

    public static AnnonceConfig config() {
        return config;
    }

    /** Envoie une annonce à tous les joueurs connectés. */
    public static void broadcast(MinecraftServer server, String type, String entete, String rawMessage, String auteur) {
        AnnonceConfig.Style style = config.style(type);
        ChatFormatting color = color(style.couleur);
        String header = (entete == null || entete.isBlank()) ? style.entete : entete;
        String message = config.autoriserCodesCouleur ? rawMessage.replace('&', '§') : rawMessage.replace("§", "");
        String plain = ChatFormatting.stripFormatting(message);
        if (plain == null) plain = message;

        int duration = config.dureeSecondes * 20;

        // --- Grand titre + sous-titre --------------------------------------------------------------
        Component title = Component.literal(header.toUpperCase(Locale.ROOT)).withStyle(color, ChatFormatting.BOLD);
        Component subtitle = plain.length() <= config.longueurMaxSousTitre
                ? Component.literal(message).withStyle(ChatFormatting.WHITE)
                : Component.literal(plain.substring(0, config.longueurMaxSousTitre - 1).trim() + "…").withStyle(ChatFormatting.WHITE);

        // --- Message encadré dans le chat ----------------------------------------------------------
        MutableComponent chat = Component.empty()
                .append(Component.literal(LIGNE).withStyle(color))
                .append("\n")
                .append(Component.literal("✦ " + header.toUpperCase(Locale.ROOT) + " ✦").withStyle(color, ChatFormatting.BOLD))
                .append("\n")
                .append(Component.literal(message).withStyle(ChatFormatting.WHITE));
        if (config.afficherAuteur && auteur != null) {
            chat.append("\n").append(Component.literal("— " + auteur).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        chat.append("\n").append(Component.literal(LIGNE).withStyle(color));

        // --- Barre du haut -------------------------------------------------------------------------
        clearBar();
        if (config.afficherBarre) {
            Component barName = Component.empty()
                    .append(Component.literal(header + " : ").withStyle(color, ChatFormatting.BOLD))
                    .append(Component.literal(message).withStyle(ChatFormatting.WHITE));
            bar = new ServerBossEvent(barName, barColor(style.couleurBarre), BossEvent.BossBarOverlay.PROGRESS);
            bar.setProgress(1f);
            ticksLeft = duration;
            totalTicks = duration;
        }

        SoundEvent sound = sound(style.son);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (config.afficherTitre) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, duration, 20));
                player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
                player.connection.send(new ClientboundSetTitleTextPacket(title));
            }
            if (config.afficherChat) player.sendSystemMessage(chat);
            if (bar != null) bar.addPlayer(player);
            if (sound != null) player.playNotifySound(sound, SoundSource.MASTER, 1.0f, 1.0f);
        }

        CitizenAnnonce.LOGGER.info("[CitizenAnnonce] [{}] {} : {} (par {})", type, header, plain, auteur);
    }

    public static void tick() {
        if (bar == null) return;
        ticksLeft--;
        if (ticksLeft <= 0) {
            clearBar();
            return;
        }
        if (ticksLeft % 5 == 0) bar.setProgress(Math.max(0f, Math.min(1f, ticksLeft / (float) totalTicks)));
    }

    /** Un joueur qui se connecte pendant une annonce voit quand même la barre. */
    public static void onJoin(ServerPlayer player) {
        if (bar != null) bar.addPlayer(player);
    }

    public static void onLeave(ServerPlayer player) {
        if (bar != null) bar.removePlayer(player);
    }

    private static void clearBar() {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }

    private static ChatFormatting color(String name) {
        ChatFormatting c = name == null ? null : ChatFormatting.getByName(name.trim().toLowerCase(Locale.ROOT));
        return (c != null && c.isColor()) ? c : ChatFormatting.GOLD;
    }

    private static BossEvent.BossBarColor barColor(String name) {
        try {
            return BossEvent.BossBarColor.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return BossEvent.BossBarColor.YELLOW;
        }
    }

    private static SoundEvent sound(String id) {
        if (id == null || id.isBlank()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id.trim());
        if (rl == null) return null;
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(rl);
        if (s == null) CitizenAnnonce.LOGGER.warn("[CitizenAnnonce] Son inconnu : {}", id);
        return s;
    }
}
