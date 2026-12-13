package auviotre.enigmatic.legacy.dev;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import auviotre.enigmatic.legacy.dev.client.DevActions;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

@Mod(EnigmaticLegacyDev.MOD_ID)
public final class EnigmaticLegacyDev {
    public static final String MOD_ID = "enigmaticlegacyplus_dev";
    private static final Logger LOG = LogUtils.getLogger();
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    private static final Set<Integer> PENDING = ConcurrentHashMap.newKeySet();

    public EnigmaticLegacyDev(IEventBus modBus) {
        modBus.addListener(EnigmaticLegacyDev::registerPayloads);
        NeoForge.EVENT_BUS.addListener(EnigmaticLegacyDev::registerCommands);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToClient(DevPayloads.Request.TYPE, DevPayloads.Request.STREAM_CODEC, (payload, context) -> DevActions.run(payload));
        registrar.playToServer(DevPayloads.Result.TYPE, DevPayloads.Result.STREAM_CODEC,
                (payload, context) -> {
                    // tools/dev.sh reads one log line per /eldev request, so only answers to sent requests are logged, on one line.
                    if (PENDING.remove(payload.id())) LOG.info("enigmaticlegacyplus_dev: result {} {}", payload.id(), payload.json().replace("\r", "\\r").replace("\n", "\\n"));
                });
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("eldev")
                .requires(source -> source.hasPermission(Commands.LEVEL_OWNERS))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("action", StringArgumentType.word())
                                .executes(context -> send(context, ""))
                                .then(Commands.argument("args", StringArgumentType.greedyString())
                                        .executes(context -> send(context, StringArgumentType.getString(context, "args")))))));
        event.getDispatcher().register(Commands.literal("eldevmayfly")
                .requires(source -> source.hasPermission(Commands.LEVEL_OWNERS))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("mayfly", BoolArgumentType.bool())
                                .executes(EnigmaticLegacyDev::setMayfly))));
    }

    /** What a server-side fly command does: the vanilla ability flag, set on the server and sent to the client. */
    private static int setMayfly(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        boolean mayfly = BoolArgumentType.getBool(context, "mayfly");
        player.getAbilities().mayfly = mayfly;
        if (!mayfly) player.getAbilities().flying = false;
        player.onUpdateAbilities();
        context.getSource().sendSuccess(() -> Component.literal("enigmaticlegacyplus_dev: mayfly " + mayfly), false);
        return 1;
    }

    private static int send(CommandContext<CommandSourceStack> context, String args) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int id = NEXT_ID.incrementAndGet();
        PENDING.add(id);
        PacketDistributor.sendToPlayer(player, new DevPayloads.Request(id, StringArgumentType.getString(context, "action"), args));
        context.getSource().sendSuccess(() -> Component.literal("enigmaticlegacyplus_dev: sent " + id), false);
        return id;
    }
}
