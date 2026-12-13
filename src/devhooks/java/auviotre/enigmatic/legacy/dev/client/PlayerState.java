package auviotre.enigmatic.legacy.dev.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import top.theillusivec4.curios.api.CuriosApi;

/** The local player as the "player" part of the state: movement, the flight abilities as the client holds them, and the curios worn. */
final class PlayerState {
    private PlayerState() {}

    static JsonObject snapshot(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        JsonObject json = new JsonObject();
        json.add("pos", vector(player.position()));
        json.add("deltaMovement", vector(player.getDeltaMovement()));
        json.addProperty("yaw", Trace.round(player.getYRot()));
        json.addProperty("pitch", Trace.round(player.getXRot()));
        json.addProperty("onGround", player.onGround());
        json.addProperty("pose", player.getPose().name());
        json.addProperty("isAutoSpinAttack", player.isAutoSpinAttack());
        json.addProperty("isFallFlying", player.isFallFlying());
        json.addProperty("isShiftKeyDown", player.isShiftKeyDown());
        json.addProperty("health", player.getHealth());
        json.addProperty("gamemode", minecraft.gameMode == null ? null : minecraft.gameMode.getPlayerMode().getName());
        json.addProperty("camera", minecraft.options.getCameraType().name());
        json.addProperty("flying", player.getAbilities().flying);
        // The raw ability flag, then what NeoForge's mayFly() makes of it and of the creative flight attribute.
        json.addProperty("mayfly", player.getAbilities().mayfly);
        json.addProperty("mayFly", player.mayFly());
        json.addProperty("creativeFlight", player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT));
        json.addProperty("experience", player.totalExperience);
        json.add("curios", curios(player));
        return json;
    }

    private static JsonArray vector(Vec3 vector) {
        JsonArray array = new JsonArray();
        array.add(Trace.round(vector.x));
        array.add(Trace.round(vector.y));
        array.add(Trace.round(vector.z));
        return array;
    }

    /** Curios slot id to the items in it, null for a slot with nothing worn. */
    private static JsonObject curios(LocalPlayer player) {
        JsonObject json = new JsonObject();
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> inventory.getCurios().forEach((slotId, handler) -> {
            JsonArray items = new JsonArray();
            for (int slot = 0; slot < handler.getStacks().getSlots(); slot++) {
                ItemStack stack = handler.getStacks().getStackInSlot(slot);
                if (!stack.isEmpty()) items.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
            json.add(slotId, items.isEmpty() ? JsonNull.INSTANCE : items);
        }));
        return json;
    }
}
