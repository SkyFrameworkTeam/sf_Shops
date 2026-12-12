package com.skyframework.shops.selftest;

import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Solo desarrollo (-Pselftest=true): lanza ShopsSelfTest al arrancar el servidor si -Dsfshops.selftest=true. */
@EventBusSubscriber(modid = "sf_shops")
public final class NeoForgeSelfTestHook {
	private NeoForgeSelfTestHook() {
	}

	@SubscribeEvent
	public static void onStarted(ServerStartedEvent event) {
		if (ShopsSelfTest.enabled()) {
			ShopsSelfTest.run(event.getServer());
		}
	}
}
