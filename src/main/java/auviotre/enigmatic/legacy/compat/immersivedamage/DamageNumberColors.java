package auviotre.enigmatic.legacy.compat.immersivedamage;

import auviotre.enigmatic.legacy.packets.client.CritTierPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import toni.immersivedamageindicators.api.CreateDamageIndicator;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Fork change: colors the numbers of Immersive Damage Indicators by critical tier.
 */
public class DamageNumberColors {
    private static final int[] COLORS = {0xFFFFFF, 0xFFE03C, 0xFF8C1A, 0xFF2E2E};
    // The number appears in the tick the new health arrives, right after the packet. An older entry belongs to a hit that dealt no damage.
    private static final int MAX_AGE = 3;
    private static final Map<Integer, Crit> PENDING = new HashMap<>();

    public static void register() {
        CreateDamageIndicator.EVENT.register((particle, message) -> message.color(COLORS[takeTier(particle.getPos())]));
    }

    public static void add(CritTierPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || packet.tier() < 1 || packet.tier() >= COLORS.length) return;
        long time = level.getGameTime();
        Crit crit = new Crit(packet.tier(), time);
        PENDING.merge(packet.entityID(), crit, (old, now) -> time - old.time <= MAX_AGE && old.tier > now.tier ? old : now);
    }

    // The event carries no entity, but the number starts exactly above the one that was hit.
    private static int takeTier(Vec3 pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return 0;
        int tier = 0;
        for (Iterator<Map.Entry<Integer, Crit>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Crit> entry = it.next();
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null || Math.abs(level.getGameTime() - entry.getValue().time) > MAX_AGE) {
                it.remove();
            } else if (Math.abs(entity.getX() - pos.x) < 1.0E-3 && Math.abs(entity.getZ() - pos.z) < 1.0E-3) {
                tier = entry.getValue().tier;
                it.remove();
            }
        }
        return tier;
    }

    private record Crit(int tier, long time) {
    }
}
