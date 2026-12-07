package auviotre.enigmatic.legacy.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * 26.1.2 port: on login, Curios 15.0.0 rebuilds each slot type at its base size and moves every curio beyond it to the
 * inventory, because bonus slots only count once the data is flagged as loaded. Scroll and spellstone slots have a base
 * size of 0, so they were emptied on every login. Curios 17 sets the flag before it copies the bonuses, as this does.
 */
@Mixin(targets = "top.theillusivec4.curios.common.inventory.CurioStacksHandler")
public class MixinCurioStacksHandler {
    @Shadow
    private boolean dataLoaded;

    @Inject(method = "copyModifiers", at = @At("HEAD"))
    private void countBonusSlots(ICurioStacksHandler other, CallbackInfo info) {
        this.dataLoaded = true;
    }
}
