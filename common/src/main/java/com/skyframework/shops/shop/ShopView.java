package com.skyframework.shops.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que el cliente necesita para pintar una tienda: ofertas y cuantas compras quedan de cada una, el dinero de la caja
 * y el saldo de quien la mira. Solo sirve para pintar: el servidor vuelve a calcularlo todo en cada compra.
 *
 * @param balance saldo del jugador que mira la tienda (-1 = sin economia o desconocido)
 */
public record ShopView(boolean admin, String ownerName, boolean moneyAvailable, List<Entry> offers, long incomeMoney, long balance) {
	/** {@code available}: compras posibles con el stock actual (-1 = infinito, tienda de administrador). */
	public record Entry(int index, Offer offer, int available) {
		public boolean outOfStock() {
			return available == 0;
		}

		private static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Entry::index,
				Offer.STREAM_CODEC, Entry::offer,
				ByteBufCodecs.VAR_INT, Entry::available,
				Entry::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, ShopView> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, ShopView::admin,
			ByteBufCodecs.STRING_UTF8, ShopView::ownerName,
			ByteBufCodecs.BOOL, ShopView::moneyAvailable,
			Entry.CODEC.apply(ByteBufCodecs.collection(ArrayList::new)), ShopView::offers,
			ByteBufCodecs.VAR_LONG, ShopView::incomeMoney,
			ByteBufCodecs.VAR_LONG, ShopView::balance,
			ShopView::new);

	public static ShopView empty() {
		return new ShopView(false, "", false, List.of(), 0, -1);
	}
}
