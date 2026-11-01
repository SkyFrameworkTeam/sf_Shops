package com.skyframework.shops.client;

import com.skyframework.shops.menu.IncomeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Caja de ingresos: objetos cobrados (solo sacar) y dinero acumulado con el boton "Retirar". */
public class IncomeScreen extends ShopScreenBase<IncomeMenu> {
	private Button withdraw;

	public IncomeScreen(IncomeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = IncomeMenu.INVENTORY_Y + 82;
		inventoryLabelY = IncomeMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		withdraw = addRenderableWidget(Button.builder(Component.translatable("sf_shops.gui.withdraw"),
						b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, IncomeMenu.BUTTON_WITHDRAW_MONEY))
				.bounds(leftPos + 110, topPos + IncomeMenu.INCOME_Y + 56, 58, 20).build());
		onViewUpdated();
	}

	@Override
	public void onViewUpdated() {
		if (withdraw != null) {
			withdraw.visible = menu.view().moneyAvailable();
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
		drawAllSlots(graphics);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		drawClipped(graphics, title, 8, 6, imageWidth - 16, 0x404040);
		graphics.drawString(font, Component.translatable("sf_shops.gui.income_items"), 8, IncomeMenu.INCOME_Y - 11, 0x404040, false);
		Component money = menu.view().moneyAvailable()
				? Component.translatable("sf_shops.gui.income_money", menu.view().incomeMoney())
				: Component.translatable("sf_shops.gui.money_disabled");
		// Con dinero el boton "Retirar" ocupa la derecha (desde x = 110).
		drawClipped(graphics, money, 8, IncomeMenu.INCOME_Y + 62, menu.view().moneyAvailable() ? 98 : imageWidth - 16, 0x404040);
		graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
	}
}
