package org.admany.quantified.core.fabric;

import net.fabricmc.api.ClientModInitializer;
import org.admany.quantified.core.common.platform.QuantifiedCoreRuntime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class QuantifiedCoreFabricClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(QuantifiedCoreFabricClient.class);

    @Override
    public void onInitializeClient() {
        QuantifiedCoreRuntime.onClientSetup(LOGGER);
    }
}
