package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;

public final class SoundLog {
    private static final int KEPT = 20;
    private static final Deque<JsonObject> sounds = new ArrayDeque<>();

    private SoundLog() {}

    public static synchronized void record(SoundInstance instance) {
        // play returns without resolving the instance when the engine is not loaded, canPlaySound() is false (a
        // silent entity) or the play event drops or replaces it. Such an instance has no volume or pitch to read.
        if (instance.getSound() == null) return;
        JsonObject entry = new JsonObject();
        entry.addProperty("id", instance.getLocation().toString());
        entry.addProperty("volume", instance.getVolume());
        entry.addProperty("pitch", instance.getPitch());
        entry.addProperty("tick", Minecraft.getInstance().level == null ? -1 : Minecraft.getInstance().level.getGameTime());
        sounds.addLast(entry);
        if (sounds.size() > KEPT) sounds.removeFirst();
    }

    static synchronized JsonArray snapshot() {
        JsonArray array = new JsonArray();
        sounds.forEach(array::add);
        return array;
    }
}
