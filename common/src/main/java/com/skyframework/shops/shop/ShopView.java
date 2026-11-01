package com.skyframework.shops.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que el cliente necesita para pintar una tienda: ofertas, cuantas compras quedan de cada una y los importes ya
 * formateados por la economia del servidor (el cliente no sabe que mod de dinero hay).
 */
public record ShopView(boolean admin, String ownerName, boolean moneyAvailable, List<Entry> offers, String incomeMoney) {
	/** {@code available}: compras posibles con el stock actual (-1 = infinito, tienda de administrador). */
	public record Entry(int index, Offer offer, int available, String moneyText) {
		public boolean outOfStock() {
			return available == 0;
		}

		private static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Entry::index,
				Offer.STREAM_CODEC, Entry::offer,
				ByteBufCodecs.VAR_INT, Entry::available,
				ByteBufCodecs.STRING_UTF8, Entry::moneyText,
				Entry::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, ShopView> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, ShopView::admin,
			ByteBufCodecs.STRING_UTF8, ShopView::ownerName,
			ByteBufCodecs.BOOL, ShopView::moneyAvailable,
			Entry.CODEC.apply(ByteBufCodecs.collection(ArrayList::new)), ShopView::offers,
			ByteBufCodecs.STRING_UTF8, ShopView::incomeMoney,
			ShopView::new);

	public static ShopView empty() {
		return new ShopView(false, "", false, List.of(), "");
	}
}
