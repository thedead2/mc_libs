package de.thedead2.mc_libs.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record SyncChunkedDataPayload(DataType dataType, ResourceLocation id, int chunkIndex, int totalChunks, byte[] chunkData) implements CustomPacketPayload {

    public static final Type<SyncChunkedDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("mc_libs", "sync_data_chunk"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncChunkedDataPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.map(DataType::valueOf, Enum::name), SyncChunkedDataPayload::dataType,
            ResourceLocation.STREAM_CODEC, SyncChunkedDataPayload::id,
            ByteBufCodecs.VAR_INT, SyncChunkedDataPayload::chunkIndex,
            ByteBufCodecs.VAR_INT, SyncChunkedDataPayload::totalChunks,
            ByteBufCodecs.BYTE_ARRAY, SyncChunkedDataPayload::chunkData,
            SyncChunkedDataPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() { return TYPE; }


    public enum DataType {
        TEXTURE
    }
}
