package com.itmecasey.barelyanimated.v121.fabric;

import com.itmecasey.barelyanimated.v121.client.BaClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() { BaClient.install(); }
}
