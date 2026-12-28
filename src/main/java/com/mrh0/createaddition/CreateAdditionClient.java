package com.mrh0.createaddition;

import com.mrh0.createaddition.event.ClientEventHandler;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAPartials;
import com.mrh0.createaddition.network.ClientPayloadHandler;
import com.mrh0.createaddition.ponder.CAPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

public class CreateAdditionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CAPartials.init();
        PonderIndex.addPlugin(new CAPonderPlugin());

        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(),
                CABlocks.TESLA_COIL.get(),
                CABlocks.BARBED_WIRE.get(),
                CABlocks.SMALL_LIGHT_CONNECTOR.get());

        ClientPayloadHandler.register();
        ClientEventHandler.register();
    }
}
