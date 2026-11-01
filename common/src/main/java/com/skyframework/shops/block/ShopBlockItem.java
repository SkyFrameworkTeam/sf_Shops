package com.skyframework.shops.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Objeto de tienda. Si lleva una tienda dentro (al romperla), el tooltip resume su contenido. */
public class ShopBlockItem extends BlockItem {
	private final String descriptionKey;

	public ShopBlockItem(Block block, Properties properties, String descriptionKey) {
		super(block, properties);
		this.descriptionKey = descriptionKey;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY));
		CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
		if (data == null) {
			return;
		}
		CompoundTag tag = data.copyTag();
		int offers = tag.getList("Offers", Tag.TAG_COMPOUND).size();
		int stock = tag.getCompound("Stock").getList("Items", Tag.TAG_COMPOUND).size();
		int income = tag.getCompound("IncomeItems").getList("Items", Tag.TAG_COMPOUND).size();
		long money = tag.getLong("IncomeMoney");
		tooltip.add(Component.translatable("sf_shops.tooltip.contents", offers, stock, income, money).withStyle(ChatFormatting.GOLD));
	}
}
