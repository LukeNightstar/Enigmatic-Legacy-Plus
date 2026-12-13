package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonObject;
import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Saves the frame that follows each client tick as screenshots/{name}/0001.png and so on, for a video made with ffmpeg afterwards. */
final class Recorder {
    private static String name = "";
    private static int ticksLeft;
    private static int taken;
    private static boolean frameDue;
    private static final AtomicInteger written = new AtomicInteger();

    private Recorder() {}

    static JsonObject start(Minecraft minecraft, String recordName, int ticks) {
        if (!recordName.matches("[A-Za-z0-9_.-]+")) throw new IllegalArgumentException("usage: record <name> <ticks>, name of letters, digits, _ . -");
        if (ticks < 1 || ticks > 10_000) throw new IllegalArgumentException("usage: record <name> <ticks 1..10000>");
        File dir = new File(new File(minecraft.gameDirectory, "screenshots"), recordName).getAbsoluteFile().toPath().normalize().toFile();
        File[] old = dir.listFiles((parent, file) -> file.matches("\\d{4,}\\.png"));
        if (old != null) for (File file : old) file.delete();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("cannot create " + dir);
        name = recordName;
        ticksLeft = ticks;
        taken = 0;
        frameDue = false;
        written.set(0);
        JsonObject json = new JsonObject();
        json.addProperty("recording", dir.getPath());
        json.addProperty("ticks", ticks);
        return json;
    }

    static void tick(Minecraft minecraft) {
        if (ticksLeft > 0 && minecraft.level != null) frameDue = true;
    }

    static void afterRender(Minecraft minecraft) {
        if (!frameDue || ticksLeft <= 0) return;
        frameDue = false;
        ticksLeft--;
        String file = String.format("%s/%04d.png", name, ++taken);
        Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> written.incrementAndGet());
    }

    static JsonObject status() {
        JsonObject json = new JsonObject();
        json.addProperty("running", ticksLeft > 0);
        json.addProperty("name", name);
        json.addProperty("ticksLeft", ticksLeft);
        json.addProperty("taken", taken);
        json.addProperty("written", written.get());
        return json;
    }
}
