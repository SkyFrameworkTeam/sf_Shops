package com.skyframework.shops.selftest;

import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Solo desarrollo (-Pselftest=true): lanza ShopsSelfTest al arrancar el servidor si -Dsfshops.selftest=true. */
@Mod.EventBusSubscriber(modid = "sf_shops")
public final class ForgeSelfTestHook {
	private ForgeSelfTestHook() {
	}

	@SubscribeEvent
	public static void onStarted(ServerStartedEvent event) {
		if (ShopsSelfTest.enabled()) {
			ShopsSelfTest.run(event.getServer());
		}
	}
}
