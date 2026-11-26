package com.lucalaure.commonsensecrafting.client;

import com.lucalaure.commonsensecrafting.DevAudit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public class CommonSenseCraftingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		if (DevAudit.requested()) {
			ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
				DevAudit.run("client");
				if (DevAudit.exitAfter()) client.stop();
			});
		}
	}
}
