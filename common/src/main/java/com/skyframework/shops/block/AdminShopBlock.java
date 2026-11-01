package com.skyframework.shops.block;

import com.mojang.serialization.MapCodec;
import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseEntityBlock;

/**
 * Tienda de administrador (stock infinito). Todo el mundo compra con clic derecho; los admins (nivel de permiso 2) la
 * gestionan con mayusculas + clic derecho y son los unicos que pueden romperla. Siempre resiste explosiones.
 */
public class AdminShopBlock extends ShopBlock {
	public static final MapCodec<AdminShopBlock> CODEC = simpleCodec(AdminShopBlock::new);

	public AdminShopBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	public boolean canManage(Player player, ShopBlockEntity shop) {
		return player.hasPermissions(2);
	}

	@Override
	public boolean canBreak(Player player, ShopBlockEntity shop) {
		return player.hasPermissions(2);
	}

	@Override
	protected boolean managesOnPlainClick(Player player, ShopBlockEntity shop) {
		return false;
	}

	@Override
	public float getExplosionResistance() {
		return 3_600_000.0F;
	}
}
