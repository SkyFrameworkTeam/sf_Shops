package com.skyframework.shops.forge;

import com.skyframework.shops.client.IncomeScreen;
import com.skyframework.shops.client.ManageScreen;
import com.skyframework.shops.client.ShopScreen;
import com.skyframework.shops.registry.ModContent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Solo cliente. Forge no tiene RegisterMenuScreensEvent: las pantallas se registran en el setup del cliente. */
final class SfShopsForgeClient {
	private SfShopsForgeClient() {
	}

	static void init(IEventBus modBus) {
		modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
			MenuScreens.register(ModContent.SHOP_MENU.get(), ShopScreen::new);
			MenuScreens.register(ModContent.MANAGE_MENU.get(), ManageScreen::new);
			MenuScreens.register(ModContent.INCOME_MENU.get(), IncomeScreen::new);
		}));
	}
}
