package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import auviotre.enigmatic.legacy.dev.DevPayloads;
import auviotre.enigmatic.legacy.dev.mixin.ChatScreenAccessor;
import auviotre.enigmatic.legacy.dev.mixin.KeyboardHandlerAccessor;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class DevActions {
    private interface Action {
        CompletableFuture<JsonObject> run(Minecraft minecraft, String args);
    }

    private record PendingScreenshot(File file, CompletableFuture<JsonObject> result) {}

    private static final Map<String, Action> ACTIONS = new TreeMap<>(Map.ofEntries(
            action("chat", DevActions::chat),
            action("type", DevActions::type),
            action("chars", DevActions::chars),
            action("enter", DevActions::enter),
            action("key", DevActions::key),
            action("keydown", (minecraft, args) -> keyEdge(minecraft, args, GLFW.GLFW_PRESS)),
            action("keyup", (minecraft, args) -> keyEdge(minecraft, args, GLFW.GLFW_RELEASE)),
            action("bindkey", DevActions::bindKey),
            action("click", (minecraft, args) -> click(minecraft, args, 0)),
            action("rclick", (minecraft, args) -> click(minecraft, args, 1)),
            action("mousedown", DevActions::mouseDown),
            action("mouseup", DevActions::mouseUp),
            action("clickslot", DevActions::clickSlot),
            action("shiftslot", DevActions::shiftSlot),
            action("use", (minecraft, args) -> aim(minecraft, true)),
            action("attack", (minecraft, args) -> aim(minecraft, false)),
            action("hover", DevActions::hover),
            action("hoverslot", DevActions::hoverSlot),
            action("screenshot", DevActions::screenshot),
            action("state", (minecraft, args) -> done(DevState.snapshot(minecraft))),
            action("guiscale", DevActions::guiScale),
            action("resize", DevActions::resize),
            action("hold", DevActions::hold),
            action("look", DevActions::look),
            action("trace", (minecraft, args) -> done(Trace.start(Integer.parseInt(words(args, 1, "trace <ticks>")[0])))),
            action("tracedump", DevActions::traceDump),
            action("record", DevActions::record)));

    private static Map.Entry<String, Action> action(String name, Action action) {
        return Map.entry(name, action);
    }

    private static final int MAX_REPLY_CHARS = 32_000;

    private static final List<PendingScreenshot> pendingScreenshots = new ArrayList<>();

    private DevActions() {}

    public static void run(DevPayloads.Request request) {
        Minecraft minecraft = Minecraft.getInstance();
        CompletableFuture<JsonObject> result;
        try {
            Action action = ACTIONS.get(request.action());
            if (action == null) throw new IllegalArgumentException("unknown action " + request.action() + ", known " + ACTIONS.keySet());
            result = action.run(minecraft, request.args().strip());
        } catch (RuntimeException e) {
            result = CompletableFuture.failedFuture(e);
        }
        result.whenComplete((json, error) -> minecraft.execute(() -> {
            String reply = encode(json, error).toString();
            // The packet holds 32767 characters at most. A longer reply would be dropped and dev.sh would wait for nothing.
            if (reply.length() > MAX_REPLY_CHARS) reply = encode(null, new IllegalStateException("reply of " + reply.length() + " characters does not fit one packet, ask for a smaller page")).toString();
            PacketDistributor.sendToServer(new DevPayloads.Result(request.id(), reply));
        }));
    }

    private static JsonObject encode(JsonObject json, Throwable error) {
        JsonObject reply = new JsonObject();
        reply.addProperty("ok", error == null);
        if (error != null) {
            Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
            reply.addProperty("error", cause.getClass().getSimpleName() + ": " + cause.getMessage());
            return reply;
        }
        json.entrySet().forEach(entry -> reply.add(entry.getKey(), entry.getValue()));
        return reply;
    }

    private static CompletableFuture<JsonObject> done(JsonObject json) {
        return CompletableFuture.completedFuture(json);
    }

    private static JsonObject json(String key, String value) {
        JsonObject json = new JsonObject();
        json.addProperty(key, value);
        return json;
    }

    private static String[] words(String args, int min, String usage) {
        String[] words = args.isEmpty() ? new String[0] : args.split("\\s+");
        if (words.length < min) throw new IllegalArgumentException("usage: " + usage);
        return words;
    }

    private static int button(String[] words, int index, int fallback) {
        return words.length > index ? Integer.parseInt(words[index]) : fallback;
    }

    private static CompletableFuture<JsonObject> chat(Minecraft minecraft, String text) {
        if (text.isEmpty()) throw new IllegalArgumentException("usage: chat <text>");
        if (minecraft.player == null) throw new IllegalStateException("not in a world");
        minecraft.gui.getChat().addRecentChat(text);
        if (text.startsWith("/")) minecraft.player.connection.sendCommand(text.substring(1));
        else minecraft.player.connection.sendChat(text);
        return done(json("sent", text));
    }

    private static CompletableFuture<JsonObject> type(Minecraft minecraft, String text) {
        if (!(minecraft.screen instanceof ChatScreen)) minecraft.setScreen(new ChatScreen(""));
        ((ChatScreenAccessor) minecraft.screen).enigmaticLegacyDev$input().setValue(text);
        return done(json("typed", text));
    }

    private static CompletableFuture<JsonObject> chars(Minecraft minecraft, String text) {
        if (text.isEmpty()) throw new IllegalArgumentException("usage: chars <text>");
        long window = minecraft.getWindow().getWindow();
        text.codePoints().forEach(codePoint -> ((KeyboardHandlerAccessor) minecraft.keyboardHandler).enigmaticLegacyDev$charTyped(window, codePoint, 0));
        return done(json("chars", text));
    }

    private static CompletableFuture<JsonObject> enter(Minecraft minecraft, String args) {
        if (!(minecraft.screen instanceof ChatScreen)) throw new IllegalStateException("chat screen is not open");
        return key(minecraft, "enter");
    }

    /**
     * A GLFW code, a vanilla key mapping by its short name (jump, sneak, sprint, forward, back, left, right, togglePerspective,
     * the key it is bound to now), or a keyboard key by name: space, f5, e, escape, left.shift (or left_shift), enter.
     */
    private static InputConstants.Key parseKey(Minecraft minecraft, String name) {
        if (name.matches("\\d+")) return InputConstants.Type.KEYSYM.getOrCreate(Integer.parseInt(name));
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if (mapping.getName().equalsIgnoreCase("key." + name) && mapping.getKey().getType() == InputConstants.Type.KEYSYM) return mapping.getKey();
        }
        String lower = name.toLowerCase(Locale.ROOT);
        String full = lower.startsWith("key.") ? lower : "key.keyboard." + lower.replace('_', '.');
        try {
            return InputConstants.getKey(full);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown key " + name + ", use a GLFW code, a key mapping like jump or sneak, or a name like space, f5, e, escape, left.shift");
        }
    }

    private static CompletableFuture<JsonObject> key(Minecraft minecraft, String args) {
        String name = words(args, 1, "key <name|glfw code>")[0];
        InputConstants.Key key = parseKey(minecraft, name);
        long window = minecraft.getWindow().getWindow();
        int scanCode = GLFW.glfwGetKeyScancode(key.getValue());
        minecraft.keyboardHandler.keyPress(window, key.getValue(), scanCode, GLFW.GLFW_PRESS, 0);
        if (name.length() == 1) ((KeyboardHandlerAccessor) minecraft.keyboardHandler).enigmaticLegacyDev$charTyped(window, name.codePointAt(0), 0);
        minecraft.keyboardHandler.keyPress(window, key.getValue(), scanCode, GLFW.GLFW_RELEASE, 0);
        JsonObject json = json("key", key.getName());
        json.addProperty("code", key.getValue());
        return done(json);
    }

    private static CompletableFuture<JsonObject> keyEdge(Minecraft minecraft, String args, int glfwAction) {
        InputConstants.Key key = parseKey(minecraft, words(args, 1, "keydown|keyup <name|glfw code>")[0]);
        HeldKeys.edge(minecraft, key, glfwAction);
        return done(json("key", key.getName()));
    }

    private static CompletableFuture<JsonObject> bindKey(Minecraft minecraft, String args) {
        String[] words = words(args, 2, "bindkey <keymapping id> <glfw key>");
        KeyMapping mapping = Arrays.stream(minecraft.options.keyMappings).filter(m -> m.getName().equals(words[0])).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no key mapping " + words[0]));
        minecraft.options.setKey(mapping, parseKey(minecraft, words[1]));
        KeyMapping.resetMapping();
        JsonObject json = json("mapping", mapping.getName());
        json.addProperty("key", mapping.getKey().getName());
        return done(json);
    }

    private static CompletableFuture<JsonObject> clickAt(Minecraft minecraft, int x, int y, int button) {
        if (minecraft.screen == null) throw new IllegalStateException("no screen is open");
        Pointer.click(minecraft, x, y, button);
        JsonObject json = new JsonObject();
        json.add("at", DevState.ints(x, y));
        json.addProperty("button", button);
        json.addProperty("screen", minecraft.screen == null ? null : minecraft.screen.getClass().getName());
        return done(json);
    }

    private static CompletableFuture<JsonObject> hoverAt(Minecraft minecraft, int x, int y) {
        Pointer.moveTo(minecraft, x, y);
        JsonObject json = new JsonObject();
        json.add("at", DevState.ints(x, y));
        return done(json);
    }

    /** Presses a button at x, y and keeps it down, so a held state can be seen; "mouseup" lets it go where the pointer is then. */
    private static CompletableFuture<JsonObject> mouseDown(Minecraft minecraft, String args) {
        String[] words = words(args, 2, "mousedown <guiX> <guiY> [button]");
        Pointer.moveTo(minecraft, Integer.parseInt(words[0]), Integer.parseInt(words[1]));
        Pointer.buttonDown(minecraft, button(words, 2, 0));
        return done(json("down", words[0] + " " + words[1]));
    }

    private static CompletableFuture<JsonObject> mouseUp(Minecraft minecraft, String args) {
        int button = args.isBlank() ? 0 : Integer.parseInt(args.strip());
        Pointer.buttonUp(minecraft, button);
        return done(json("up", String.valueOf(button)));
    }

    private static CompletableFuture<JsonObject> click(Minecraft minecraft, String args, int defaultButton) {
        String[] words = words(args, 2, "click <guiX> <guiY> [button]");
        return clickAt(minecraft, Integer.parseInt(words[0]), Integer.parseInt(words[1]), button(words, 2, defaultButton));
    }

    private static CompletableFuture<JsonObject> hover(Minecraft minecraft, String args) {
        if (args.equals("off")) {
            Pointer.release();
            return done(json("pointer", "released"));
        }
        String[] words = words(args, 2, "hover <guiX> <guiY> | hover off");
        return hoverAt(minecraft, Integer.parseInt(words[0]), Integer.parseInt(words[1]));
    }

    private static int[] slotCenter(Minecraft minecraft, String index) {
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> screen)) throw new IllegalStateException("no container screen is open");
        List<Slot> slots = screen.getMenu().slots;
        int i = Integer.parseInt(index);
        if (i < 0 || i >= slots.size()) throw new IllegalArgumentException("slot " + i + " out of 0.." + (slots.size() - 1));
        Slot slot = slots.get(i);
        return new int[] {screen.getGuiLeft() + slot.x + 8, screen.getGuiTop() + slot.y + 8};
    }

    private static CompletableFuture<JsonObject> clickSlot(Minecraft minecraft, String args) {
        String[] words = words(args, 1, "clickslot <menu slot index> [button]");
        int[] at = slotCenter(minecraft, words[0]);
        return clickAt(minecraft, at[0], at[1], button(words, 1, 0));
    }

    /**
     * Right-click or left-click on whatever the crosshair is on, through the same game-mode calls as the mouse buttons, which a window
     * without focus never sends. Like the real right-click, a use that no block took goes on to the item in the main hand, in the air too.
     */
    private static CompletableFuture<JsonObject> aim(Minecraft minecraft, boolean use) {
        if (minecraft.player == null || minecraft.gameMode == null || minecraft.screen != null) throw new IllegalStateException("not in the world with no screen open");
        HitResult hit = minecraft.hitResult;
        if (hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            boolean worked = use
                    ? minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, block).consumesAction()
                    : minecraft.gameMode.startDestroyBlock(block.getBlockPos(), block.getDirection());
            if (worked || !use) {
                minecraft.player.swing(InteractionHand.MAIN_HAND);
                return done(json(use ? "use" : "attack", worked ? "block " + block.getBlockPos().toShortString() : "refused"));
            }
        }
        if (use) {
            InteractionResult result = minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
            if (result.consumesAction()) {
                if (result.shouldSwing()) minecraft.player.swing(InteractionHand.MAIN_HAND);
                return done(json("use", "item"));
            }
            return done(json("use", "refused"));
        }
        if (hit instanceof EntityHitResult entity) {
            minecraft.gameMode.attack(minecraft.player, entity.getEntity());
            minecraft.player.swing(InteractionHand.MAIN_HAND);
            return done(json("attack", "entity " + entity.getEntity().getName().getString()));
        }
        throw new IllegalStateException("the crosshair is on " + (hit == null ? "nothing" : hit.getType()));
    }

    /** Screen.hasShiftDown polls the real keyboard, so a shift-click is sent as the quick-move click the screen would have made. */
    private static CompletableFuture<JsonObject> shiftSlot(Minecraft minecraft, String args) {
        String[] words = words(args, 1, "shiftslot <menu slot index>");
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> screen) || minecraft.player == null || minecraft.gameMode == null) {
            throw new IllegalStateException("no container screen is open");
        }
        int slot = Integer.parseInt(words[0]);
        if (slot < 0 || slot >= screen.getMenu().slots.size()) throw new IllegalArgumentException("slot " + slot + " out of 0.." + (screen.getMenu().slots.size() - 1));
        minecraft.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slot, 0, ClickType.QUICK_MOVE, minecraft.player);
        return done(json("shiftslot", words[0]));
    }

    private static CompletableFuture<JsonObject> hoverSlot(Minecraft minecraft, String args) {
        int[] at = slotCenter(minecraft, words(args, 1, "hoverslot <menu slot index>")[0]);
        return hoverAt(minecraft, at[0], at[1]);
    }

    private static CompletableFuture<JsonObject> screenshot(Minecraft minecraft, String name) {
        if (!name.matches("[A-Za-z0-9_.-]+")) throw new IllegalArgumentException("usage: screenshot <name>, name of letters, digits, _ . -");
        File file = minecraft.gameDirectory.toPath().resolve("screenshots").resolve(name + ".png").toAbsolutePath().normalize().toFile();
        file.delete();
        CompletableFuture<JsonObject> result = new CompletableFuture<>();
        pendingScreenshots.add(new PendingScreenshot(file, result));
        return result;
    }

    static void grabPendingScreenshots(Minecraft minecraft) {
        for (PendingScreenshot shot : pendingScreenshots) {
            Screenshot.grab(minecraft.gameDirectory, shot.file().getName(), minecraft.getMainRenderTarget(), message -> {
                if (shot.file().isFile()) shot.result().complete(json("path", shot.file().getPath()));
                else shot.result().completeExceptionally(new IllegalStateException(message.getString()));
            });
        }
        pendingScreenshots.clear();
    }

    private static CompletableFuture<JsonObject> guiScale(Minecraft minecraft, String args) {
        int scale = Integer.parseInt(words(args, 1, "guiscale <n>")[0]);
        minecraft.options.guiScale().set(scale);
        minecraft.resizeDisplay();
        JsonObject json = new JsonObject();
        json.addProperty("guiScale", minecraft.getWindow().getGuiScale());
        json.add("guiSize", DevState.ints(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight()));
        return done(json);
    }

    private static CompletableFuture<JsonObject> resize(Minecraft minecraft, String args) {
        String[] words = words(args, 2, "resize <width> <height>");
        int width = Integer.parseInt(words[0]);
        int height = Integer.parseInt(words[1]);
        GLFW.glfwSetWindowSize(minecraft.getWindow().getWindow(), width, height);
        JsonObject json = new JsonObject();
        json.add("requested", DevState.ints(width, height));
        return done(json);
    }

    /**
     * Presses a key and lets it go after that many client ticks, which a movement key needs to register. A delay presses
     * it that many ticks later, and groups after a comma press further keys in the same call, so that two keys can go down
     * an exact number of ticks apart. A trailing "repeat" after a key's words also sends a GLFW_REPEAT event on every tick the
     * key is down, as an OS does for a held key.
     */
    private static CompletableFuture<JsonObject> hold(Minecraft minecraft, String args) {
        String usage = "hold <key> <ticks 1..1200> [delay 0..1200] [repeat][, <key> <ticks> [delay] [repeat]]...";
        List<Runnable> presses = new ArrayList<>();
        JsonArray keys = new JsonArray();
        for (String group : args.split(",")) {
            String[] words = words(group.trim(), 2, usage);
            boolean repeat = words[words.length - 1].equalsIgnoreCase("repeat");
            if (repeat) words = Arrays.copyOf(words, words.length - 1);
            if (words.length < 2 || words.length > 3) throw new IllegalArgumentException("usage: " + usage);
            InputConstants.Key key = parseKey(minecraft, words[0]);
            int ticks = Integer.parseInt(words[1]);
            int delay = words.length > 2 ? Integer.parseInt(words[2]) : 0;
            if (ticks < 1 || ticks > 1200 || delay < 0 || delay > 1200) throw new IllegalArgumentException("usage: " + usage);
            presses.add(() -> HeldKeys.hold(minecraft, key, ticks, delay, repeat));
            keys.add(key.getName() + " " + ticks + " " + delay + (repeat ? " repeat" : ""));
        }
        presses.forEach(Runnable::run);
        JsonObject json = new JsonObject();
        json.add("held", keys);
        return done(json);
    }

    private static CompletableFuture<JsonObject> look(Minecraft minecraft, String args) {
        String[] words = words(args, 2, "look <yaw> <pitch>");
        if (minecraft.player == null) throw new IllegalStateException("not in a world");
        float yaw = Float.parseFloat(words[0]);
        float pitch = Mth.clamp(Float.parseFloat(words[1]), -90F, 90F);
        LocalPlayer player = minecraft.player;
        player.setYRot(yaw);
        player.setXRot(pitch);
        // The previous values too, or the camera and the sent rotation would blend from the old direction.
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
        JsonObject json = new JsonObject();
        json.addProperty("yaw", player.getYRot());
        json.addProperty("pitch", player.getXRot());
        return done(json);
    }

    private static CompletableFuture<JsonObject> traceDump(Minecraft minecraft, String args) {
        String[] words = words(args, 0, "tracedump [from [count]]");
        int from = words.length > 0 ? Integer.parseInt(words[0]) : 0;
        int count = words.length > 1 ? Integer.parseInt(words[1]) : Trace.MAX_TICKS;
        return done(Trace.dump(from, count));
    }

    private static CompletableFuture<JsonObject> record(Minecraft minecraft, String args) {
        String[] words = words(args, 2, "record <name> <ticks>");
        return done(Recorder.start(minecraft, words[0], Integer.parseInt(words[1])));
    }
}
