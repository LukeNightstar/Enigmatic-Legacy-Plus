package auviotre.enigmatic.legacy.dev;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class DevPayloads {
    private DevPayloads() {}

    public record Request(int id, String action, String args) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(EnigmaticLegacyDev.id("request"));
        public static final StreamCodec<ByteBuf, Request> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Request::id,
                ByteBufCodecs.STRING_UTF8, Request::action,
                ByteBufCodecs.STRING_UTF8, Request::args,
                Request::new);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Result(int id, String json) implements CustomPacketPayload {
        public static final Type<Result> TYPE = new Type<>(EnigmaticLegacyDev.id("result"));
        public static final StreamCodec<ByteBuf, Result> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Result::id,
                ByteBufCodecs.STRING_UTF8, Result::json,
                Result::new);

        @Override
        public Type<Result> type() {
            return TYPE;
        }
    }
}
