package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Keys the driver pressed that it lets go of after a number of client ticks, as a player holding a key for that long would. */
final class HeldKeys {
    private static final class Held {
        final InputConstants.Key key;
        final boolean repeat;
        int delayLeft;
        int ticksLeft;

        Held(InputConstants.Key key, boolean repeat, int delayLeft, int ticksLeft) {
            this.key = key;
            this.repeat = repeat;
            this.delayLeft = delayLeft;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final List<Held> held = new ArrayList<>();

    private HeldKeys() {}

    static void edge(Minecraft minecraft, InputConstants.Key key, int glfwAction) {
        minecraft.keyboardHandler.keyPress(minecraft.getWindow().getWindow(), key.getValue(), GLFW.glfwGetKeyScancode(key.getValue()), glfwAction, 0);
    }

    /**
     * Presses after `delay` client ticks, now when it is 0. The tick that follows the press is the first to see the key down,
     * and the key is let go after the tick number `ticks` from there. Two keys of one call keep the distance of their delays.
     * With `repeat`, every tick between the press and the release also gets a GLFW_REPEAT event, as an OS sends while a key is held.
     */
    static void hold(Minecraft minecraft, InputConstants.Key key, int ticks, int delay, boolean repeat) {
        if (delay == 0) edge(minecraft, key, GLFW.GLFW_PRESS);
        held.add(new Held(key, repeat, delay, ticks));
    }

    static void tick(Minecraft minecraft) {
        for (Iterator<Held> it = held.iterator(); it.hasNext(); ) {
            Held entry = it.next();
            if (entry.delayLeft > 0) {
                if (--entry.delayLeft == 0) edge(minecraft, entry.key, GLFW.GLFW_PRESS);
                continue;
            }
            if (--entry.ticksLeft > 0) {
                if (entry.repeat) edge(minecraft, entry.key, GLFW.GLFW_REPEAT);
                continue;
            }
            edge(minecraft, entry.key, GLFW.GLFW_RELEASE);
            it.remove();
        }
    }

    static JsonArray snapshot() {
        JsonArray array = new JsonArray();
        held.forEach(entry -> array.add(entry.key.getName() + " " + entry.ticksLeft + (entry.delayLeft > 0 ? " in " + entry.delayLeft : "") + (entry.repeat ? " repeat" : "")));
        return array;
    }
}
