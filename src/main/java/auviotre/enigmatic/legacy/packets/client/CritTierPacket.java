package auviotre.enigmatic.legacy.packets.client;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fork change: tells the attacker the tier of the critical hit that just landed, so the damage number can be colored.
 */
public record CritTierPacket(int entityID, int tier) implements CustomPacketPayload {
    public static final Type<CritTierPacket> TYPE = new Type<>(EnigmaticLegacy.location("crit_tier_client"));
    public static final StreamCodec<ByteBuf, CritTierPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CritTierPacket::entityID,
            ByteBufCodecs.VAR_INT, CritTierPacket::tier,
            CritTierPacket::new
    );

    public static void send(Player attacker, Entity target, int tier) {
        // The channel is optional, so a client with an older version of the mod lacks it and sending to it would throw. A fake player has no channel to ask.
        if (attacker instanceof ServerPlayer player && !player.isFakePlayer() && player.connection.hasChannel(TYPE)) {
            Entity entity = target instanceof PartEntity<?> part ? part.getParent() : target;
            PacketDistributor.sendToPlayer(player, new CritTierPacket(entity.getId(), tier));
        }
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
