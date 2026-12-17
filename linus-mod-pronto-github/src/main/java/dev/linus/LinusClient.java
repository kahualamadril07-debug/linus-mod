package dev.linus;

import dev.linus.entity.*;
import dev.linus.registry.LinusRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class LinusClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(LinusClientLayer.LINUS,LinusModel::getTexturedModelData);
        EntityRendererRegistry.register(LinusRegistry.LINUS,LinusRenderer::new);
    }
}
