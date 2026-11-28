package io.github.nucleartnt;

import net.fabricmc.api.ClientModInitializer;

public class NuclearTntClient implements ClientModInitializer {
    public static final String MOD_ID = "nuclear_tnt";

    @Override
    public void onInitializeClient() {
        NukeConfig.load();
        NukeManager.init();
    }
}
