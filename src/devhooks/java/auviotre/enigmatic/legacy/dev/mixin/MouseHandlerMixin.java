package auviotre.enigmatic.legacy.dev.mixin;

import auviotre.enigmatic.legacy.dev.client.Pointer;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void enigmaticLegacyDev$keepDriverPointer(long window, double xpos, double ypos, CallbackInfo ci) {
        if (Pointer.isDriven()) ci.cancel();
    }
}
