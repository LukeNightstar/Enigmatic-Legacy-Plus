package auviotre.enigmatic.legacy.dev.client;

import auviotre.enigmatic.legacy.dev.EnigmaticLegacyDev;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = EnigmaticLegacyDev.MOD_ID, dist = Dist.CLIENT)
public final class DevClient {
    public DevClient() {
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, event -> {
            Pointer.apply(Minecraft.getInstance());
            DevState.beginFrame();
        });
        NeoForge.EVENT_BUS.addListener(RenderTooltipEvent.Pre.class, event -> DevState.captureTooltip(event.getComponents()));
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Post.class, event -> {
            DevState.endFrame();
            DevActions.grabPendingScreenshots(Minecraft.getInstance());
            Recorder.afterRender(Minecraft.getInstance());
            Trace.frame(Minecraft.getInstance());
        });
        // Post, so a sample is the state the tick left behind and a held key lets go after the tick that last saw it.
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Minecraft minecraft = Minecraft.getInstance();
            HeldKeys.tick(minecraft);
            Trace.tick(minecraft);
            Recorder.tick(minecraft);
            Reconnect.tick(minecraft);
        });
    }
}
