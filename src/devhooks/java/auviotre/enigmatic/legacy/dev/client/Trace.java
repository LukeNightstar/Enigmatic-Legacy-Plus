package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One sample of the local player per client tick, for movement that lasts a few ticks. */
final class Trace {
    static final int MAX_TICKS = 200;
    /** The result packet holds at most 32767 characters, and a page stops well before that. */
    private static final int PAGE_CHARS = 28_000;
    private static final String[] COLUMNS = {
            "tick", "x", "y", "z", "dx", "dy", "dz", "yaw", "pitch", "ground", "spin", "pose", "height", "fallFly", "sneak", "jump", "flying", "mayfly", "hurt", "camY", "camHit", "camLow"};

    private static final List<JsonArray> samples = new ArrayList<>();
    private static int ticksLeft;
    /** The camera height of the last frame, and the frames since the last sample whose camera was this close to a block. */
    private static double cameraY;
    private static int cameraHits;
    /** The lowest camera height above the feet as drawn, over the frames since the last sample. */
    private static double cameraAboveFeet = Double.MAX_VALUE;
    /** As near as the camera's near plane (0.05) reaches, so that a hit is a frame that can show the inside of a block. */
    private static final double CAMERA_REACH = 0.1;

    private Trace() {}

    static JsonObject start(int ticks) {
        if (ticks < 1 || ticks > MAX_TICKS) throw new IllegalArgumentException("usage: trace <ticks 1.." + MAX_TICKS + ">");
        samples.clear();
        ticksLeft = ticks;
        cameraHits = 0;
        JsonObject json = new JsonObject();
        json.addProperty("tracing", ticks);
        return json;
    }

    static void tick(Minecraft minecraft) {
        if (ticksLeft <= 0 || minecraft.player == null || minecraft.level == null) return;
        samples.add(sample(minecraft.player, minecraft.level.getGameTime()));
        cameraHits = 0;
        cameraAboveFeet = Double.MAX_VALUE;
        ticksLeft--;
    }

    /** After each frame, for a camera that goes into a block between two ticks. */
    static void frame(Minecraft minecraft) {
        if (ticksLeft <= 0 || minecraft.level == null) return;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        cameraY = eye.y;
        if (minecraft.player != null) {
            float partialTick = minecraft.getTimer().getGameTimeDeltaPartialTick(true);
            cameraAboveFeet = Math.min(cameraAboveFeet, eye.y - minecraft.player.getPosition(partialTick).y);
        }
        if (!minecraft.level.noCollision(AABB.ofSize(eye, CAMERA_REACH, CAMERA_REACH, CAMERA_REACH))) cameraHits++;
    }

    /** At most `count` samples from index `from`. A page that would pass the packet limit ends early, and "next" says where to go on. */
    static JsonObject dump(int from, int count) {
        JsonObject json = new JsonObject();
        json.addProperty("running", ticksLeft > 0);
        json.addProperty("recorded", samples.size());
        json.addProperty("from", from);
        JsonArray columns = new JsonArray();
        for (String column : COLUMNS) columns.add(column);
        json.add("columns", columns);
        JsonArray rows = new JsonArray();
        int chars = 0;
        int index = from;
        for (; index < samples.size() && index < from + count; index++) {
            chars += samples.get(index).toString().length() + 1;
            if (chars > PAGE_CHARS) break;
            rows.add(samples.get(index));
        }
        json.add("samples", rows);
        if (index < samples.size()) json.addProperty("next", index);
        return json;
    }

    static JsonObject status() {
        JsonObject json = new JsonObject();
        json.addProperty("running", ticksLeft > 0);
        json.addProperty("recorded", samples.size());
        json.addProperty("ticksLeft", ticksLeft);
        return json;
    }

    private static JsonArray sample(LocalPlayer player, long gameTime) {
        Vec3 position = player.position();
        Vec3 delta = player.getDeltaMovement();
        JsonArray row = new JsonArray();
        row.add(gameTime);
        row.add(round(position.x));
        row.add(round(position.y));
        row.add(round(position.z));
        row.add(round(delta.x));
        row.add(round(delta.y));
        row.add(round(delta.z));
        row.add(round(player.getYRot()));
        row.add(round(player.getXRot()));
        row.add(flag(player.onGround()));
        row.add(flag(player.isAutoSpinAttack()));
        row.add(player.getPose().name());
        row.add(round(player.getBoundingBox().getYsize()));
        row.add(flag(player.isFallFlying()));
        row.add(flag(player.isShiftKeyDown()));
        row.add(flag(player.input.jumping));
        row.add(flag(player.getAbilities().flying));
        row.add(flag(player.getAbilities().mayfly));
        row.add(player.hurtTime);
        row.add(round(cameraY));
        row.add(cameraHits);
        row.add(cameraAboveFeet == Double.MAX_VALUE ? null : round(cameraAboveFeet));
        return row;
    }

    static double round(double value) {
        return Math.round(value * 10_000D) / 10_000D;
    }

    private static int flag(boolean value) {
        return value ? 1 : 0;
    }
}
