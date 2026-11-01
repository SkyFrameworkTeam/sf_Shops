package com.skyframework.shops.shop;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Una oferta: el objeto que se vende (su cantidad = unidades por compra, con sus componentes) y el precio, que es
 * dinero o un trueque de hasta {@link #MAX_BARTER} objetos.
 */
public final class Offer {
	public static final int MAX_BARTER = 3;

	public enum PriceType { MONEY, BARTER }

	private ItemStack result = ItemStack.EMPTY;
	private PriceType priceType = PriceType.BARTER;
	private long money;
	private final List<ItemStack> barter = new ArrayList<>(List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));

	public ItemStack result() {
		return result;
	}

	public void setResult(ItemStack stack) {
		result = stack.copy();
	}

	public PriceType priceType() {
		return priceType;
	}

	public void setPriceType(PriceType type) {
		priceType = type;
	}

	public long money() {
		return money;
	}

	public void setMoney(long amount) {
		money = Math.max(0, amount);
	}

	public ItemStack barter(int index) {
		return barter.get(index);
	}

	public void setBarter(int index, ItemStack stack) {
		barter.set(index, stack.copy());
	}

	/** Objetos pedidos en el trueque, sin huecos vacios. */
	public List<ItemStack> barterItems() {
		List<ItemStack> list = new ArrayList<>();
		for (ItemStack stack : barter) {
			if (!stack.isEmpty()) {
				list.add(stack);
			}
		}
		return list;
	}

	/** Lista para vender: tiene objeto y un precio valido. Las incompletas no se muestran a los clientes. */
	public boolean isComplete() {
		if (result.isEmpty()) {
			return false;
		}
		return priceType == PriceType.MONEY ? money > 0 : !barterItems().isEmpty();
	}

	public Offer copy() {
		Offer copy = new Offer();
		copy.result = result.copy();
		copy.priceType = priceType;
		copy.money = money;
		for (int i = 0; i < MAX_BARTER; i++) {
			copy.barter.set(i, barter.get(i).copy());
		}
		return copy;
	}

	public CompoundTag save(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		if (!result.isEmpty()) {
			tag.put("Result", result.save(registries));
		}
		tag.putString("PriceType", priceType.name());
		tag.putLong("Money", money);
		ListTag list = new ListTag();
		for (int i = 0; i < MAX_BARTER; i++) {
			ItemStack stack = barter.get(i);
			if (!stack.isEmpty()) {
				CompoundTag entry = (CompoundTag) stack.save(registries);
				entry.putByte("Index", (byte) i);
				list.add(entry);
			}
		}
		tag.put("Barter", list);
		return tag;
	}

	public static Offer load(CompoundTag tag, HolderLookup.Provider registries) {
		Offer offer = new Offer();
		if (tag.contains("Result", Tag.TAG_COMPOUND)) {
			offer.result = ItemStack.parseOptional(registries, tag.getCompound("Result"));
		}
		try {
			offer.priceType = PriceType.valueOf(tag.getString("PriceType"));
		} catch (IllegalArgumentException e) {
			offer.priceType = PriceType.BARTER;
		}
		offer.money = Math.max(0, tag.getLong("Money"));
		ListTag list = tag.getList("Barter", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompound(i);
			int index = entry.getByte("Index");
			if (index >= 0 && index < MAX_BARTER) {
				offer.barter.set(index, ItemStack.parseOptional(registries, entry));
			}
		}
		return offer;
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.of(
			(buf, offer) -> {
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, offer.result);
				buf.writeEnum(offer.priceType);
				ByteBufCodecs.VAR_LONG.encode(buf, offer.money);
				for (ItemStack stack : offer.barter) {
					ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
				}
			},
			buf -> {
				Offer offer = new Offer();
				offer.result = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
				offer.priceType = buf.readEnum(PriceType.class);
				offer.money = ByteBufCodecs.VAR_LONG.decode(buf);
				for (int i = 0; i < MAX_BARTER; i++) {
					offer.barter.set(i, ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
				}
				return offer;
			});
}
