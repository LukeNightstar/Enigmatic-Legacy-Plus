package auviotre.enigmatic.legacy.dev.client;

import com.mojang.blaze3d.platform.Window;
import auviotre.enigmatic.legacy.dev.mixin.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;

/** The mouse position Minecraft reads, held by the driver so real cursor moves never reach the game and the OS cursor never moves. */
public final class Pointer {
    private static boolean driven;
    private static double guiX;
    private static double guiY;

    private Pointer() {}

    public static boolean isDriven() {
        return driven;
    }

    static double guiX() {
        return guiX;
    }

    static double guiY() {
        return guiY;
    }

    static void moveTo(Minecraft minecraft, int x, int y) {
        driven = true;
        guiX = x + 0.5;
        guiY = y + 0.5;
        apply(minecraft);
    }

    static void release() {
        driven = false;
    }

    static void apply(Minecraft minecraft) {
        if (!driven) return;
        Window window = minecraft.getWindow();
        MouseHandlerAccessor mouse = (MouseHandlerAccessor) minecraft.mouseHandler;
        mouse.enigmaticLegacyDev$setXpos(guiX * window.getScreenWidth() / window.getGuiScaledWidth());
        mouse.enigmaticLegacyDev$setYpos(guiY * window.getScreenHeight() / window.getGuiScaledHeight());
    }

    static void click(Minecraft minecraft, int x, int y, int button) {
        moveTo(minecraft, x, y);
        buttonDown(minecraft, button);
        buttonUp(minecraft, button);
    }

    static void buttonDown(Minecraft minecraft, int button) {
        ((MouseHandlerAccessor) minecraft.mouseHandler).enigmaticLegacyDev$onPress(minecraft.getWindow().getWindow(), button, 1, 0);
    }

    static void buttonUp(Minecraft minecraft, int button) {
        ((MouseHandlerAccessor) minecraft.mouseHandler).enigmaticLegacyDev$onPress(minecraft.getWindow().getWindow(), button, 0, 0);
    }
}
