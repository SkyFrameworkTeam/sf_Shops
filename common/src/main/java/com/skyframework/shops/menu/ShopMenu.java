package com.skyframework.shops.menu;

import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopTransactions;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Escaparate (lo que ven los clientes). No tiene ranuras: el boton "Comprar" de la oferta N envia el clic de boton de
 * menu estandar de vanilla con id N, y la compra se hace entera en el servidor.
 */
public class ShopMenu extends AbstractShopMenu {
	/** Cliente. */
	public ShopMenu(int containerId, Inventory inventory, ShopOpenData data) {
		super(ModContent.SHOP_MENU.get(), containerId, data.pos(), null, data.view());
	}

	/** Servidor. */
	public ShopMenu(int containerId, Inventory inventory, ShopBlockEntity shop, ShopView view) {
		super(ModContent.SHOP_MENU.get(), containerId, shop.getBlockPos(), shop, view);
	}

	@Override
	public boolean isManager() {
		return false;
	}

	@Override
	public boolean clickMenuButton(Player player, int offerIndex) {
		if (shop != null && player instanceof ServerPlayer serverPlayer) {
			ShopTransactions.Result result = ShopTransactions.buy(serverPlayer, shop, offerIndex);
			if (!result.message().getString().isEmpty()) {
				ShopNetwork.sendMessage(serverPlayer, result.message());
			}
			if (result.success()) {
				ShopNetwork.syncViewers(shop);
			}
		}
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
