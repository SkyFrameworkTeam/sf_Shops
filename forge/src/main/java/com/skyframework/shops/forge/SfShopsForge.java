package com.skyframework.shops.forge;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.shop.ShopTransactions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(SfShops.MOD_ID)
public class SfShopsForge {
	public SfShopsForge(FMLJavaModLoadingContext context) {
		IEventBus modBus = context.getModEventBus();
		ForgePlatform platform = new ForgePlatform();
		SfShops.init(platform);
		platform.attach(modBus);
		MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
			Economies.reset();
			ShopTransactions.clearCooldowns();
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			SfShopsForgeClient.init(modBus);
		}
	}
}
