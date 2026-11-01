package com.skyframework.shops.shop;

import com.skyframework.shops.block.AdminShopBlock;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Estado de una tienda: ofertas, dueno y (solo tiendas de jugador) stock y caja de ingresos. Todo se guarda en el NBT
 * del bloque, asi que persiste al reiniciar y al descargar chunks. No implementa Container: las tolvas no pueden
 * meter ni sacar nada.
 */
public class ShopBlockEntity extends BlockEntity {
	/**
	 * Huecos del stock y de la caja de ingresos (multiplo de 9). Cambiarlo es seguro hacia arriba: el NBT guarda cada
	 * objeto con su numero de hueco, asi que las tiendas antiguas (27) cargan igual. Bajarlo perderia lo de los huecos
	 * que dejan de existir.
	 */
	public static final int SLOTS = 54;
	public static final int ROWS = SLOTS / 9;
	public static final int STOCK_SIZE = SLOTS;
	public static final int INCOME_SIZE = SLOTS;

	private UUID owner;
	private String ownerName = "";
	private final List<Offer> offers = new ArrayList<>();
	private final SimpleContainer stock = new SimpleContainer(STOCK_SIZE);
	private final SimpleContainer incomeItems = new SimpleContainer(INCOME_SIZE);
	private long incomeMoney;
	/** Ya se entrego el objeto de la tienda al romperla (no volver a soltarlo en onRemove). No se guarda. */
	private boolean dropHandled;

	public ShopBlockEntity(BlockPos pos, BlockState state) {
		super(ModContent.SHOP_BLOCK_ENTITY.get(), pos, state);
		stock.addListener(container -> setChanged());
		incomeItems.addListener(container -> setChanged());
	}

	public boolean isAdmin() {
		return getBlockState().getBlock() instanceof AdminShopBlock;
	}

	public UUID owner() {
		return owner;
	}

	public String ownerName() {
		return ownerName;
	}

	public void setOwner(Player player) {
		owner = player.getUUID();
		ownerName = player.getGameProfile().getName();
		setChanged();
	}

	public boolean isOwner(Player player) {
		return owner != null && owner.equals(player.getUUID());
	}

	public List<Offer> offers() {
		return offers;
	}

	public SimpleContainer stock() {
		return stock;
	}

	public SimpleContainer incomeItems() {
		return incomeItems;
	}

	public long incomeMoney() {
		return incomeMoney;
	}

	public void setIncomeMoney(long amount) {
		incomeMoney = Math.max(0, amount);
		setChanged();
	}

	public boolean isDropHandled() {
		return dropHandled;
	}

	public void setDropHandled() {
		dropHandled = true;
	}

	/** Compras posibles de una oferta con el stock actual: -1 = infinito (administrador), 0 = sin stock. */
	public int available(Offer offer) {
		if (isAdmin()) {
			return -1;
		}
		int perPurchase = offer.result().getCount();
		if (perPurchase <= 0) {
			return 0;
		}
		return ItemLists.count(stock.getItems(), ItemLists.sameAs(offer.result())) / perPurchase;
	}

	/**
	 * Compras cuyo pago en objetos cabe en la caja de ingresos (-1 = sin limite: admin o precio en dinero). Se simula
	 * sobre una copia, compra a compra, hasta el stock disponible o el tope de compras de golpe.
	 */
	public int maxByIncome(Offer offer) {
		if (isAdmin() || offer.priceType() != Offer.PriceType.BARTER || offer.barterItems().isEmpty()) {
			return -1;
		}
		int limit = Math.min(available(offer), ShopsConfig.get().maxPurchaseQuantity);
		List<ItemStack> copy = ItemLists.copy(incomeItems.getItems());
		for (int n = 0; n < limit; n++) {
			if (!ItemLists.insertAll(copy, offer.barterItems())) {
				return n;
			}
		}
		return limit;
	}

	/**
	 * Vista para el cliente {@code viewer}. {@code forManager}: incluye tambien las ofertas incompletas (las que se estan
	 * editando).
	 */
	public ShopView view(ServerPlayer viewer, boolean forManager) {
		MinecraftServer server = viewer.server;
		EconomyProvider economy = Economies.get(server);
		List<ShopView.Entry> entries = new ArrayList<>();
		for (int i = 0; i < offers.size(); i++) {
			Offer offer = offers.get(i);
			if (!forManager && !offer.isComplete()) {
				continue;
			}
			if (!forManager && offer.priceType() == Offer.PriceType.MONEY && economy == null) {
				continue; // sin economia no se puede pagar con dinero: no se muestra al cliente
			}
			entries.add(new ShopView.Entry(i, offer.copy(), available(offer), maxByIncome(offer)));
		}
		long balance = economy != null ? economy.balance(viewer) : -1;
		ShopsConfig config = ShopsConfig.get();
		return new ShopView(isAdmin(), ownerName, economy != null, entries, incomeMoney, balance,
				config.maxPurchaseQuantity, config.barterMatchComponents);
	}

	public void markChanged() {
		setChanged();
	}

	/** Sin ofertas, stock ni ingresos: se suelta como un objeto normal (apilable con otros nuevos). */
	public boolean isEmptyShop() {
		return offers.isEmpty() && stock.isEmpty() && incomeItems.isEmpty() && incomeMoney == 0;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (owner != null) {
			tag.putUUID("Owner", owner);
			tag.putString("OwnerName", ownerName);
		}
		ListTag list = new ListTag();
		for (Offer offer : offers) {
			list.add(offer.save(registries));
		}
		tag.put("Offers", list);
		CompoundTag stockTag = new CompoundTag();
		ContainerHelper.saveAllItems(stockTag, stock.getItems(), registries);
		tag.put("Stock", stockTag);
		CompoundTag incomeTag = new CompoundTag();
		ContainerHelper.saveAllItems(incomeTag, incomeItems.getItems(), registries);
		tag.put("IncomeItems", incomeTag);
		tag.putLong("IncomeMoney", incomeMoney);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
		ownerName = tag.getString("OwnerName");
		offers.clear();
		ListTag list = tag.getList("Offers", Tag.TAG_COMPOUND);
		int max = Math.max(ShopsConfig.get().maxOffers, list.size()); // no se pierden ofertas si se baja el maximo
		for (int i = 0; i < list.size() && i < max; i++) {
			offers.add(Offer.load(list.getCompound(i), registries));
		}
		stock.clearContent();
		ContainerHelper.loadAllItems(tag.getCompound("Stock"), stock.getItems(), registries);
		incomeItems.clearContent();
		ContainerHelper.loadAllItems(tag.getCompound("IncomeItems"), incomeItems.getItems(), registries);
		incomeMoney = Math.max(0, tag.getLong("IncomeMoney"));
	}
}
