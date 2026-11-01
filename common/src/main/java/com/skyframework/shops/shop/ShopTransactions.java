package com.skyframework.shops.shop;

import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.economy.Economies;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Compras. Solo se ejecutan en el servidor, en su hilo principal (los paquetes y los clics de menu llegan ahi), asi que
 * nunca hay dos compras a la vez sobre la misma tienda. Cada compra:
 * <ol>
 *   <li>Simula todo sobre copias: cobro en objetos, salida del stock, entrada en el inventario del cliente y en la
 *   caja de ingresos.</li>
 *   <li>Si algo no cabe o falta, devuelve el error sin haber tocado nada.</li>
 *   <li>Cobra el dinero (lo unico que puede fallar ya), y si sale bien vuelca las copias sobre lo real.</li>
 * </ol>
 * Cerrar la GUI o desconectarse no puede dejar una compra a medias: no hay ningun paso entre ticks.
 */
public final class ShopTransactions {
	private static final Map<UUID, Long> LAST_PURCHASE = new HashMap<>();

	private ShopTransactions() {
	}

	public record Result(boolean success, Component message) {
		static Result fail(String key, Object... args) {
			return new Result(false, Component.translatable("sf_shops.msg." + key, args).withStyle(ChatFormatting.RED));
		}

		static Result ok(Component message) {
			return new Result(true, message);
		}
	}

	public static void clearCooldowns() {
		LAST_PURCHASE.clear();
	}

	public static Result buy(ServerPlayer player, ShopBlockEntity shop, int offerIndex) {
		long now = player.server.getTickCount();
		Long last = LAST_PURCHASE.get(player.getUUID());
		if (last != null && now - last < ShopsConfig.get().purchaseCooldownTicks) {
			return new Result(false, Component.empty()); // clic repetido: se ignora en silencio
		}
		LAST_PURCHASE.put(player.getUUID(), now);

		if (offerIndex < 0 || offerIndex >= shop.offers().size()) {
			return Result.fail("offer_gone");
		}
		Offer offer = shop.offers().get(offerIndex);
		if (!offer.isComplete()) {
			return Result.fail("offer_gone");
		}
		boolean admin = shop.isAdmin();
		if (!admin && shop.isOwner(player)) {
			return Result.fail("own_shop");
		}
		if (!admin && shop.available(offer) == 0) {
			return Result.fail("out_of_stock"); // antes que el precio: el cliente ve el motivo real
		}

		EconomyProvider economy = null;
		if (offer.priceType() == Offer.PriceType.MONEY) {
			economy = Economies.get(player.server);
			if (economy == null) {
				return Result.fail("money_unavailable");
			}
			long balance = economy.balance(player);
			if (balance >= 0 && balance < offer.money()) {
				return Result.fail("not_enough_money", economy.format(offer.money()));
			}
		}

		// --- Simulacion sobre copias ---
		List<ItemStack> playerItems = ItemLists.copy(player.getInventory().items);
		List<ItemStack> stockItems = admin ? null : ItemLists.copy(shop.stock().getItems());
		List<ItemStack> incomeItems = admin ? null : ItemLists.copy(shop.incomeItems().getItems());

		List<ItemStack> paid = new ArrayList<>();
		if (offer.priceType() == Offer.PriceType.BARTER) {
			for (ItemStack required : offer.barterItems()) {
				List<ItemStack> taken = ItemLists.take(playerItems, ItemLists.acceptsAsPayment(required), required.getCount());
				if (taken == null) {
					return Result.fail("not_enough_items", required.getCount(), required.getHoverName());
				}
				paid.addAll(taken);
			}
		}

		List<ItemStack> delivered;
		if (admin) {
			delivered = List.of(offer.result().copy());
		} else {
			delivered = ItemLists.take(stockItems, ItemLists.sameAs(offer.result()), offer.result().getCount());
			if (delivered == null) {
				return Result.fail("out_of_stock");
			}
		}

		if (!ItemLists.insertAll(playerItems, delivered)) {
			return Result.fail("inventory_full");
		}

		long newIncomeMoney = admin ? 0 : shop.incomeMoney();
		if (!admin) {
			if (offer.priceType() == Offer.PriceType.BARTER) {
				if (!ItemLists.insertAll(incomeItems, paid)) {
					return Result.fail("income_full");
				}
			} else {
				try {
					newIncomeMoney = Math.addExact(shop.incomeMoney(), offer.money());
				} catch (ArithmeticException e) {
					return Result.fail("income_full");
				}
			}
		}

		// --- Ejecucion: el cobro en dinero es lo unico que aun puede fallar, por eso va primero ---
		if (economy != null && !economy.withdraw(player, offer.money())) {
			return Result.fail("not_enough_money", economy.format(offer.money()));
		}
		List<ItemStack> realInventory = player.getInventory().items;
		for (int i = 0; i < realInventory.size(); i++) {
			realInventory.set(i, playerItems.get(i));
		}
		player.getInventory().setChanged();
		if (!admin) {
			for (int i = 0; i < stockItems.size(); i++) {
				shop.stock().setItem(i, stockItems.get(i));
			}
			for (int i = 0; i < incomeItems.size(); i++) {
				shop.incomeItems().setItem(i, incomeItems.get(i));
			}
			shop.setIncomeMoney(newIncomeMoney);
			shop.markChanged();
		}
		// El escaparate no tiene ranuras del inventario del jugador: se envia el inventario aparte para que el cliente
		// vea al momento lo que ha comprado y pagado.
		player.inventoryMenu.broadcastChanges();
		player.containerMenu.broadcastChanges();

		if (!admin && shop.available(offer) == 0) {
			notifyOwnerOutOfStock(player, shop, offer);
		}
		return Result.ok(Component.translatable("sf_shops.msg.bought", offer.result().getCount(), offer.result().getHoverName())
				.withStyle(ChatFormatting.GREEN));
	}

	private static void notifyOwnerOutOfStock(ServerPlayer buyer, ShopBlockEntity shop, Offer offer) {
		if (!ShopsConfig.get().notifyOwnerOutOfStock || shop.owner() == null) {
			return;
		}
		ServerPlayer owner = buyer.server.getPlayerList().getPlayer(shop.owner());
		if (owner != null) {
			owner.sendSystemMessage(Component.translatable("sf_shops.msg.owner_out_of_stock",
					offer.result().getHoverName(),
					shop.getBlockPos().getX(), shop.getBlockPos().getY(), shop.getBlockPos().getZ()).withStyle(ChatFormatting.GOLD));
		}
	}
}
