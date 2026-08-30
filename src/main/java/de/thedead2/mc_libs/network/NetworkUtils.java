package de.thedead2.mc_libs.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;


public class NetworkUtils {
    private static final int CHUNK_SIZE = 32768; // 32 KB
    private static final Map<ResourceLocation, Map<Integer, byte[]>> DATA_CHUNK_CACHE = new HashMap<>();

    public static void sendInChunks(SyncChunkedDataPayload.DataType dataType, ResourceLocation id, byte[] dataBytes, Logger logger, Consumer<CustomPacketPayload> sender) {
        int totalChunks = (int) Math.ceil((double) dataBytes.length / CHUNK_SIZE);

        for (int i = 0; i < totalChunks; i++) {
            int start = i * CHUNK_SIZE;
            int end = Math.min(dataBytes.length, start + CHUNK_SIZE);

            byte[] chunk = Arrays.copyOfRange(dataBytes, start, end);

            logger.debug("Sending data chunk {}/{} of type {} for id '{}'", i + 1, totalChunks, dataType, id);
            sender.accept(new SyncChunkedDataPayload(dataType, id, i, totalChunks, chunk));
        }
    }

    public static void acceptChunkedSync(SyncChunkedDataPayload.DataType targetDataType, SyncChunkedDataPayload payload, Logger logger, BiConsumer<ResourceLocation, byte[]> dataConsumer) {
        if (targetDataType != payload.dataType()) return;

        ResourceLocation id = payload.id();

        logger.debug("Received data chunk {}/{} of type {} for id '{}'", payload.chunkIndex() + 1, payload.totalChunks(), targetDataType, id);
        DATA_CHUNK_CACHE.computeIfAbsent(id, k -> new HashMap<>())
                        .put(payload.chunkIndex(), payload.chunkData());

        Map<Integer, byte[]> receivedChunks = DATA_CHUNK_CACHE.get(id);

        if (receivedChunks.size() == payload.totalChunks()) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();

            for (int i = 0; i < payload.totalChunks(); i++) {
                try {
                    buffer.write(receivedChunks.get(i));
                }
                catch (IOException e) {
                    logger.error("Error recreating data of type {} with id '{}' from chunks", targetDataType, id, e);
                    DATA_CHUNK_CACHE.remove(id);
                    return;
                }
            }

            byte[] completeDataBytes = buffer.toByteArray();
            DATA_CHUNK_CACHE.remove(id);
            dataConsumer.accept(id, completeDataBytes);
        }
    }
}
