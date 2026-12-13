package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Window;
import auviotre.enigmatic.legacy.dev.mixin.ChatComponentAccessor;
import auviotre.enigmatic.legacy.dev.mixin.ClientTextTooltipAccessor;
import auviotre.enigmatic.legacy.dev.mixin.ToastComponentAccessor;
import auviotre.enigmatic.legacy.dev.mixin.ToastInstanceAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

final class DevState {
    private static final int CHAT_LINES = 10;

    private static List<List<String>> frameTooltips = new ArrayList<>();
    private static List<List<String>> lastFrameTooltips = List.of();

    private DevState() {}

    static void beginFrame() {
        frameTooltips = new ArrayList<>();
    }

    static void captureTooltip(List<ClientTooltipComponent> components) {
        frameTooltips.add(components.stream()
                .filter(ClientTextTooltip.class::isInstance)
                .map(c -> text(((ClientTextTooltipAccessor) c).enigmaticLegacyDev$text()))
                .toList());
    }

    static void endFrame() {
        lastFrameTooltips = frameTooltips;
    }

    static JsonObject snapshot(Minecraft minecraft) {
        JsonObject state = new JsonObject();
        Screen screen = minecraft.screen;
        state.addProperty("screen", screen == null ? null : screen.getClass().getName());
        if (minecraft.player != null) {
            ItemStack carried = screen instanceof AbstractContainerScreen<?> container
                    ? container.getMenu().getCarried()
                    : minecraft.player.containerMenu.getCarried();
            state.add("carried", stack(carried));
            state.add("player", PlayerState.snapshot(minecraft));
            JsonArray inventory = new JsonArray();
            minecraft.player.getInventory().items.forEach(item -> inventory.add(stack(item)));
            state.add("inventory", inventory);
        }
        JsonArray tooltips = new JsonArray();
        lastFrameTooltips.forEach(lines -> tooltips.add(strings(lines)));
        state.add("tooltips", tooltips);
        state.add("sounds", SoundLog.snapshot());
        state.add("toasts", toasts(minecraft));
        state.add("chat", chat(minecraft));
        state.add("pointer", pointer());
        state.add("held", HeldKeys.snapshot());
        state.add("trace", Trace.status());
        state.add("record", Recorder.status());
        state.add("window", window(minecraft.getWindow()));
        state.addProperty("fps", minecraft.getFps());
        return state;
    }

    private static JsonElement stack(ItemStack stack) {
        if (stack.isEmpty()) return JsonNull.INSTANCE;
        JsonObject json = new JsonObject();
        json.addProperty("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        json.addProperty("count", stack.getCount());
        return json;
    }

    private static JsonArray toasts(Minecraft minecraft) {
        JsonArray toasts = new JsonArray();
        for (Object instance : ((ToastComponentAccessor) minecraft.getToasts()).enigmaticLegacyDev$visible()) {
            Toast toast = ((ToastInstanceAccessor) instance).enigmaticLegacyDev$toast();
            JsonObject json = new JsonObject();
            json.addProperty("class", toast.getClass().getName());
            json.add("text", strings(toastText(toast)));
            toasts.add(json);
        }
        return toasts;
    }

    private static List<String> toastText(Toast toast) {
        List<String> text = new ArrayList<>();
        for (Class<?> type = toast.getClass(); type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!field.trySetAccessible()) continue;
                try {
                    addText(text, field.get(Modifier.isStatic(field.getModifiers()) ? null : toast));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return text;
    }

    private static void addText(List<String> text, Object value) {
        switch (value) {
            case Component component -> text.add(component.getString());
            case FormattedCharSequence sequence -> text.add(text(sequence));
            case List<?> list -> list.forEach(element -> addText(text, element));
            case null, default -> {}
        }
    }

    private static JsonArray chat(Minecraft minecraft) {
        List<GuiMessage> newestFirst = ((ChatComponentAccessor) minecraft.gui.getChat()).enigmaticLegacyDev$allMessages();
        JsonArray lines = new JsonArray();
        for (int i = Math.min(CHAT_LINES, newestFirst.size()) - 1; i >= 0; i--) lines.add(newestFirst.get(i).content().getString());
        return lines;
    }

    private static JsonElement pointer() {
        if (!Pointer.isDriven()) return JsonNull.INSTANCE;
        JsonObject json = new JsonObject();
        json.addProperty("x", (int) Pointer.guiX());
        json.addProperty("y", (int) Pointer.guiY());
        return json;
    }

    private static JsonObject window(Window window) {
        JsonObject json = new JsonObject();
        json.addProperty("guiScale", window.getGuiScale());
        json.add("guiSize", ints(window.getGuiScaledWidth(), window.getGuiScaledHeight()));
        json.add("windowSize", ints(window.getScreenWidth(), window.getScreenHeight()));
        json.add("framebufferSize", ints(window.getWidth(), window.getHeight()));
        return json;
    }

    static String text(FormattedCharSequence sequence) {
        StringBuilder builder = new StringBuilder();
        sequence.accept((index, style, codePoint) -> {
            builder.appendCodePoint(codePoint);
            return true;
        });
        return builder.toString();
    }

    private static JsonArray strings(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    static JsonArray ints(int... values) {
        JsonArray array = new JsonArray();
        for (int value : values) array.add(value);
        return array;
    }
}
