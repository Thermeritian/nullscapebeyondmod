package net.thmrite.nullscapebeyond.server.classnetwork;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public record GliderEventPayload(Kind kind, float value) implements CustomPacketPayload {
    public enum Kind { OPEN, CLOSE, JUMP, BONK, POSE_ON, POSE_OFF }

    public static final CustomPacketPayload.Type<GliderEventPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "glider_event"));

    public static final StreamCodec<ByteBuf, GliderEventPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Mth.clamp(i, 0, Kind.values().length - 1)], Kind::ordinal),
            GliderEventPayload::kind,
            ByteBufCodecs.FLOAT, GliderEventPayload::value,
            GliderEventPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
