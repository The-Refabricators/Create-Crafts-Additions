package com.mrh0.createaddition.event;

import com.mrh0.createaddition.debug.CADebugger;
import com.mrh0.createaddition.item.WireSpool;
import com.mrh0.createaddition.network.ObservePacketPayload;
import com.mrh0.createaddition.sound.CASoundScapes;
import com.mrh0.createaddition.util.Util;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemStack;

public class ClientEventHandler {
    public static boolean clientRenderHeldWire = false;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ObservePacketPayload.tick();
            CADebugger.tick();
            updateHeldWire(client);
            CASoundScapes.tick();
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new ResourceReloadListener());
    }

    private static void updateHeldWire(Minecraft client) {
        if (client.player == null) return;
        ItemStack stack = client.player.getInventory().getSelected();
        if (stack.isEmpty() || WireSpool.isRemover(stack.getItem())) return;
        clientRenderHeldWire = Util.getWireNodeOfSpools(stack) != null;
    }
}
