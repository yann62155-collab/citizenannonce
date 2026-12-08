package fr.citizen.annonce;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.util.Locale;
import java.util.Map;

@Mod(CitizenAnnonce.MOD_ID)
public final class CitizenAnnonce {
    public static final String MOD_ID = "citizenannonce";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CitizenAnnonce() {
    }

    @EventBusSubscriber(modid = MOD_ID, bus = EventBusSubscriber.Bus.GAME)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onServerStarted(ServerStartedEvent event) {
            AnnonceManager.start();
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            AnnonceManager.stop();
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            AnnonceManager.tick();
        }

        @SubscribeEvent
        public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) AnnonceManager.onJoin(player);
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) AnnonceManager.onLeave(player);
        }

        @SubscribeEvent
        public static void onRegisterCommands(RegisterCommandsEvent event) {
            register(event.getDispatcher());
        }
    }

    // --- Commande /annonce ----------------------------------------------------------------------

    /** Propose les types (alerte, info…) au début du message. */
    private static final SuggestionProvider<CommandSourceStack> TYPES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    AnnonceManager.config().types.keySet().stream(), builder);

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("annonce")
                .requires(s -> s.hasPermission(2))
                .executes(CitizenAnnonce::help)
                .then(Commands.literal("aide").executes(CitizenAnnonce::help))
                .then(Commands.literal("types").executes(CitizenAnnonce::listTypes))
                .then(Commands.literal("recharger").executes(ctx -> {
                    AnnonceManager.reload();
                    ctx.getSource().sendSuccess(() -> Component.literal("[Annonce] Configuration rechargée ("
                            + AnnonceManager.config().types.size() + " type(s)).").withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }))
                // /annonce titre "Garde royale" Fermeture des portes de la capitale
                .then(Commands.literal("titre")
                        .then(Commands.argument("entete", StringArgumentType.string())
                                .then(Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(ctx -> send(ctx, null,
                                                StringArgumentType.getString(ctx, "entete"),
                                                StringArgumentType.getString(ctx, "message"))))))
                // /annonce <message>  ou  /annonce alerte <message>
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .suggests(TYPES)
                        .executes(ctx -> {
                            String text = StringArgumentType.getString(ctx, "message").trim();
                            String type = null;
                            int space = text.indexOf(' ');
                            if (space > 0) {
                                String first = text.substring(0, space).toLowerCase(Locale.ROOT);
                                if (AnnonceManager.config().types.containsKey(first)) {
                                    type = first;
                                    text = text.substring(space + 1).trim();
                                }
                            }
                            return send(ctx, type, null, text);
                        })));
    }

    private static int send(CommandContext<CommandSourceStack> ctx, String type, String entete, String message) {
        if (message == null || message.isBlank()) {
            ctx.getSource().sendFailure(Component.literal("[Annonce] Le message est vide."));
            return 0;
        }
        String t = type != null ? type : AnnonceManager.config().typeParDefaut;
        AnnonceManager.broadcast(ctx.getSource().getServer(), t, entete, message, ctx.getSource().getTextName());
        return 1;
    }

    private static int listTypes(CommandContext<CommandSourceStack> ctx) {
        MutableComponent c = Component.literal("[Annonce] Types disponibles :").withStyle(ChatFormatting.GOLD);
        for (Map.Entry<String, AnnonceConfig.Style> e : AnnonceManager.config().types.entrySet()) {
            ChatFormatting color = ChatFormatting.getByName(e.getValue().couleur.toLowerCase(Locale.ROOT));
            c.append("\n").append(Component.literal(" • " + e.getKey()).withStyle(color != null && color.isColor() ? color : ChatFormatting.WHITE))
                    .append(Component.literal(" → « " + e.getValue().entete + " »"
                            + (e.getKey().equals(AnnonceManager.config().typeParDefaut) ? " (par défaut)" : "")).withStyle(ChatFormatting.GRAY));
        }
        ctx.getSource().sendSuccess(() -> c, false);
        return 1;
    }

    private static int help(CommandContext<CommandSourceStack> ctx) {
        MutableComponent c = Component.literal("[Annonce] Commandes :").withStyle(ChatFormatting.GOLD)
                .append(line("/annonce <message>", "annonce du Royaume"))
                .append(line("/annonce alerte <message>", "annonce rouge (aussi : info, evenement)"))
                .append(line("/annonce titre \"<titre>\" <message>", "titre personnalisé"))
                .append(line("/annonce types", "liste des types"))
                .append(line("/annonce recharger", "recharge config/citizenannonce.json"))
                .append(Component.literal("\nCodes couleur : &c rouge, &e jaune, &l gras…").withStyle(ChatFormatting.DARK_GRAY));
        ctx.getSource().sendSuccess(() -> c, false);
        return 1;
    }

    private static Component line(String cmd, String desc) {
        return Component.literal("\n " + cmd).withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" : " + desc).withStyle(ChatFormatting.GRAY));
    }
}
