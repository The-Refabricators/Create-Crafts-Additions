package com.mrh0.createaddition.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

public class CAPackets {
    public static void register() {
        PayloadTypeRegistry.playC2S().register(ObservePacketPayload.TYPE, ObservePacketPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(EnergyNetworkPacketPayload.TYPE, EnergyNetworkPacketPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(TimeRemainingPacketPayload.TYPE, TimeRemainingPacketPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ObservePacketPayload.TYPE, (payload, context) -> observe(payload, context.player()));
    }

    private static void observe(ObservePacketPayload payload, ServerPlayer player) {
        // The position comes from the client; never load a chunk for it.
        if (!player.level().isLoaded(payload.pos())) return;
        BlockEntity be = player.level().getBlockEntity(payload.pos());
        if (!(be instanceof IObserveBlockEntity observed)) return;
        observed.onObserved(player, payload);
        Packet<ClientGamePacketListener> update = be.getUpdatePacket();
        if (update != null) player.connection.send(update);
    }
}
