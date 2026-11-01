package com.skyframework.shops.block;

import com.mojang.serialization.MapCodec;
import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Tienda de jugador: el dueno la gestiona con clic derecho y es el unico que la rompe (y los admins, para moderar). */
public class PlayerShopBlock extends ShopBlock {
	public static final MapCodec<PlayerShopBlock> CODEC = simpleCodec(PlayerShopBlock::new);

	public PlayerShopBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	public boolean canManage(Player player, ShopBlockEntity shop) {
		return shop.isOwner(player);
	}

	@Override
	public boolean canBreak(Player player, ShopBlockEntity shop) {
		return shop.isOwner(player) || player.hasPermissions(2);
	}

	@Override
	protected boolean managesOnPlainClick(Player player, ShopBlockEntity shop) {
		return true;
	}
}
