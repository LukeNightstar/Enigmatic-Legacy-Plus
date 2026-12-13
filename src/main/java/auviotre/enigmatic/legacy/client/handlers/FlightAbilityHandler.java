package auviotre.enigmatic.legacy.client.handlers;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * Fork change: flight items grant flight through the {@link NeoForgeMod#CREATIVE_FLIGHT} attribute, which leaves
 * {@link Abilities#mayfly} false. Client mods that read that field, such as animation mods, then do not see the
 * player as able to fly. This raises the field on the client only, for as long as the attribute grants flight,
 * and afterwards puts back what the server last sent. The server's abilities are never changed.
 */
@EventBusSubscriber(modid = EnigmaticLegacy.MODID, value = Dist.CLIENT)
public class FlightAbilityHandler {
    private static Abilities raised = null;
    private static boolean serverMayfly = false;

    @SubscribeEvent
    private static void onClientTick(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) apply(player);
    }

    public static void onServerAbilities(LocalPlayer player, boolean mayfly) {
        if (raised == player.getAbilities()) serverMayfly = mayfly;
        apply(player);
    }

    private static void apply(LocalPlayer player) {
        Abilities abilities = player.getAbilities();
        if (raised != abilities) raised = null;
        if (player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) > 0) {
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                raised = abilities;
                serverMayfly = false;
            }
        } else if (raised != null) {
            abilities.mayfly = serverMayfly;
            raised = null;
        }
    }
}
