package com.mrh0.createaddition.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ClientPayloadHandler {
    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(EnergyNetworkPacketPayload.TYPE, (payload, context) ->
                EnergyNetworkPacketPayload.updateClientCache(payload.pos(), payload.demand(), payload.buff()));
        ClientPlayNetworking.registerGlobalReceiver(TimeRemainingPacketPayload.TYPE, (payload, context) ->
                TimeRemainingPacketPayload.updateClientCache(payload.timeRemaining()));
    }
}
