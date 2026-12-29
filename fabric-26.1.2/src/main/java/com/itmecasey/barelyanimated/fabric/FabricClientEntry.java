package com.itmecasey.barelyanimated.fabric;

import com.itmecasey.barelyanimated.fabric.client.BaClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BaClient.install();
    }
}
