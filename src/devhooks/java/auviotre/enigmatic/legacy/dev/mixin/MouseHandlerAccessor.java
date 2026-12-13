package auviotre.enigmatic.legacy.dev.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("xpos")
    void enigmaticLegacyDev$setXpos(double xpos);

    @Accessor("ypos")
    void enigmaticLegacyDev$setYpos(double ypos);

    @Invoker("onPress")
    void enigmaticLegacyDev$onPress(long window, int button, int action, int modifiers);
}
