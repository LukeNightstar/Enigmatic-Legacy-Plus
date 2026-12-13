package auviotre.enigmatic.legacy.dev.mixin;

import auviotre.enigmatic.legacy.dev.client.SoundLog;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundManager.class)
abstract class SoundManagerMixin {
    // At RETURN because the instance resolves its sound, and so its volume and pitch, inside play.
    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("RETURN"))
    private void enigmaticLegacyDev$logSound(SoundInstance instance, CallbackInfo ci) {
        SoundLog.record(instance);
    }
}
