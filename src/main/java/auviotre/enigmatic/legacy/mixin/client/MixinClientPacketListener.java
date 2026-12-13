package auviotre.enigmatic.legacy.mixin.client;

import auviotre.enigmatic.legacy.client.handlers.FlightAbilityHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Fork change: see FlightAbilityHandler
@OnlyIn(Dist.CLIENT)
@Mixin(ClientPacketListener.class)
public class MixinClientPacketListener {
    @Inject(method = "handlePlayerAbilities", at = @At("TAIL"))
    private void onPlayerAbilities(ClientboundPlayerAbilitiesPacket packet, CallbackInfo info) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) FlightAbilityHandler.onServerAbilities(player, packet.canFly());
    }
}
