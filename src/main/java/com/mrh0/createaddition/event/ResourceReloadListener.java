package com.mrh0.createaddition.event;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.sound.CASoundScapes;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public class ResourceReloadListener implements SimpleSynchronousResourceReloadListener {
    @Override
    public ResourceLocation getFabricId() {
        return CreateAddition.asResource("soundscapes");
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        CASoundScapes.invalidateAll();
    }
}
