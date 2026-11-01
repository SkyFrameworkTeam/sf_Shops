package com.skyframework.shops.client;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.ManageMenu;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Panel de gestion. Arriba se edita la oferta seleccionada: objeto que se vende (ranura de la izquierda, la cantidad
 * del objeto es la que se vende por compra), tipo de precio y precio (dinero o hasta 3 objetos). Debajo, el stock
 * (tienda de jugador) y el inventario. Las ofertas sin stock se marcan en rojo.
 */
public class ManageScreen extends ShopScreenBase<ManageMenu> {
	private Button priceTypeButton;
	private EditBox moneyBox;
	private Button moneyOk;
	private int lastSelected = -1;

	public ManageScreen(ManageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = ManageMenu.INVENTORY_Y + 82;
		inventoryLabelY = ManageMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		int x = leftPos;
		int y = topPos;
		addRenderableWidget(small("<", ManageMenu.BUTTON_PREV, x + 92, y + 16, "sf_shops.gui.prev"));
		addRenderableWidget(small(">", ManageMenu.BUTTON_NEXT, x + 112, y + 16, "sf_shops.gui.next"));
		addRenderableWidget(small("+", ManageMenu.BUTTON_ADD, x + 132, y + 16, "sf_shops.gui.add_offer"));
		addRenderableWidget(small("-", ManageMenu.BUTTON_DELETE, x + 152, y + 16, "sf_shops.gui.delete_offer"));
		priceTypeButton = addRenderableWidget(Button.builder(Component.empty(), b -> click(ManageMenu.BUTTON_TOGGLE_PRICE))
				.bounds(x + 28, y + ManageMenu.TEMPLATE_Y - 2, 72, 20)
				.tooltip(Tooltip.create(Component.translatable("sf_shops.gui.price_type_tooltip"))).build());
		moneyBox = addRenderableWidget(new EditBox(font, x + 9, y + 63, 90, 14, Component.translatable("sf_shops.gui.price")));
		moneyBox.setHint(Component.translatable("sf_shops.gui.price_hint").withStyle(ChatFormatting.DARK_GRAY));
		moneyBox.setFilter(text -> text.isEmpty() || text.matches("\\d{0,15}"));
		moneyBox.setMaxLength(15);
		moneyOk = addRenderableWidget(Button.builder(Component.translatable("sf_shops.gui.set"), b -> sendMoney())
				.bounds(x + 102, y + 60, 30, 20).build());
		if (!menu.isAdminShop()) {
			addRenderableWidget(Button.builder(Component.translatable("sf_shops.gui.income"), b -> click(ManageMenu.BUTTON_INCOME))
					.bounds(x + 96, y + ManageMenu.STOCK_Y - 16, 72, 14).build());
		}
		lastSelected = -1;
		onViewUpdated();
	}

	private Button small(String label, int id, int x, int y, String tooltip) {
		return Button.builder(Component.literal(label), b -> click(id)).bounds(x, y, 18, 18)
				.tooltip(Tooltip.create(Component.translatable(tooltip))).build();
	}

	private void click(int id) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
	}

	private void sendMoney() {
		String text = moneyBox.getValue();
		if (!text.isEmpty()) {
			SfShops.platform().sendToServer(new ShopNetwork.SetMoneyPayload(menu.containerId, Long.parseLong(text)));
		}
	}

	private ShopView.Entry selectedEntry() {
		List<ShopView.Entry> offers = menu.view().offers();
		int index = menu.selectedIndex();
		return index >= 0 && index < offers.size() ? offers.get(index) : null;
	}

	@Override
	public void onViewUpdated() {
		if (priceTypeButton == null) {
			return;
		}
		ShopView.Entry entry = selectedEntry();
		boolean hasOffer = entry != null;
		boolean money = hasOffer && entry.offer().priceType() == Offer.PriceType.MONEY;
		priceTypeButton.active = hasOffer;
		priceTypeButton.setMessage(money ? Component.translatable("sf_shops.gui.price_money") : Component.translatable("sf_shops.gui.price_barter"));
		moneyBox.visible = money;
		moneyOk.visible = money;
		if (money && (menu.selectedIndex() != lastSelected || !moneyBox.isFocused())) {
			moneyBox.setValue(entry.offer().money() > 0 ? String.valueOf(entry.offer().money()) : "");
		}
		lastSelected = menu.selectedIndex();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (menu.selectedIndex() != lastSelected) {
			onViewUpdated(); // el indice seleccionado llega por DataSlot, a veces despues de la vista
		}
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (moneyBox.isFocused()) {
			if (keyCode == 257 || keyCode == 335) { // Enter
				sendMoney();
				return true;
			}
			if (keyCode != 256) { // Esc cierra la pantalla como siempre
				return moneyBox.keyPressed(keyCode, scanCode, modifiers) || true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
		drawAllSlots(graphics);
		ShopView.Entry entry = selectedEntry();
		if (entry != null && entry.offer().priceType() == Offer.PriceType.MONEY) {
			// Con precio en dinero las ranuras de trueque no se usan: se atenuan.
			graphics.fill(leftPos + ManageMenu.BARTER_X - 1, topPos + ManageMenu.TEMPLATE_Y - 1,
					leftPos + ManageMenu.BARTER_X + 3 * 18 - 1, topPos + ManageMenu.TEMPLATE_Y + 17, 0x80C6C6C6);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		List<ShopView.Entry> offers = menu.view().offers();
		long outOfStock = offers.stream().filter(e -> e.offer().isComplete() && e.outOfStock()).count();
		int titleWidth = imageWidth - 16;
		if (outOfStock > 0) {
			Component warn = Component.translatable("sf_shops.gui.offers_out_of_stock", outOfStock).withStyle(ChatFormatting.RED);
			graphics.drawString(font, warn, imageWidth - 8 - font.width(warn), 6, 0xFFFFFF, false);
			titleWidth -= font.width(warn) + 6;
		}
		drawClipped(graphics, title, 8, 6, titleWidth, 0x404040);
		// Dos lineas cortas a la izquierda de los botones < > + - (que empiezan en x = 92).
		int textWidth = 82;
		ShopView.Entry entry = selectedEntry();
		if (entry == null) {
			drawClipped(graphics, Component.translatable("sf_shops.gui.no_offers_manage"), 8, 17, textWidth, 0x404040);
			drawClipped(graphics, Component.translatable("sf_shops.gui.no_offers_hint"), 8, 27, textWidth, 0x606060);
		} else {
			drawClipped(graphics, Component.translatable("sf_shops.gui.offer_n", menu.selectedIndex() + 1, offers.size()), 8, 17, textWidth, 0x404040);
			Component status;
			if (!entry.offer().isComplete()) {
				status = Component.translatable("sf_shops.gui.incomplete").withStyle(ChatFormatting.DARK_GRAY);
			} else if (entry.available() < 0) {
				status = Component.translatable("sf_shops.gui.infinite");
			} else if (entry.outOfStock()) {
				status = Component.translatable("sf_shops.gui.out_of_stock").withStyle(ChatFormatting.RED);
			} else {
				status = Component.translatable("sf_shops.gui.available", entry.available()).withStyle(ChatFormatting.DARK_GREEN);
			}
			drawClipped(graphics, status, 8, 27, textWidth, 0x404040);
		}
		if (menu.isAdminShop()) {
			drawClipped(graphics, Component.translatable("sf_shops.gui.admin_stock"), 8, ManageMenu.STOCK_Y + 20, imageWidth - 16, 0x404040);
		} else {
			drawClipped(graphics, Component.translatable("sf_shops.gui.stock"), 8, ManageMenu.STOCK_Y - 11, 84, 0x404040);
		}
		graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
	}
}
