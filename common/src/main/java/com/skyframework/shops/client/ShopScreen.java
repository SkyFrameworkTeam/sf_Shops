package com.skyframework.shops.client;

import com.skyframework.shops.menu.ShopMenu;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Escaparate: lista de ofertas (objeto x cantidad, precio, estado) con un boton "Comprar" por fila. Si una oferta no
 * tiene stock se sigue mostrando, con el boton bloqueado y el texto "Sin stock".
 */
public class ShopScreen extends ShopScreenBase<ShopMenu> {
	private static final int ROWS = 6;
	private static final int ROW_HEIGHT = 24;
	private static final int LIST_Y = 20;
	private static final int BUTTON_WIDTH = 54;

	private final List<Button> buyButtons = new ArrayList<>();
	private int scroll;

	public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = 248;
		imageHeight = LIST_Y + ROWS * ROW_HEIGHT + 10;
	}

	@Override
	protected void init() {
		super.init();
		rebuildButtons();
	}

	@Override
	public void onViewUpdated() {
		List<ShopView.Entry> offers = menu.view().offers();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, offers.size() - ROWS)));
		rebuildButtons();
	}

	private void rebuildButtons() {
		buyButtons.forEach(this::removeWidget);
		buyButtons.clear();
		List<ShopView.Entry> offers = menu.view().offers();
		for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
			ShopView.Entry entry = offers.get(scroll + row);
			boolean available = !entry.outOfStock();
			// Sin stock el boton queda bloqueado; el motivo ya se lee en rojo a su izquierda.
			Button button = Button.builder(Component.translatable("sf_shops.gui.buy"),
							b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, entry.index()))
					.bounds(leftPos + buttonX(), topPos + LIST_Y + row * ROW_HEIGHT + 2, BUTTON_WIDTH, 20)
					.build();
			button.active = available;
			buyButtons.add(addRenderableWidget(button));
		}
	}

	private int buttonX() {
		return imageWidth - 8 - BUTTON_WIDTH;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int max = Math.max(0, menu.view().offers().size() - ROWS);
		int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
		if (next != scroll) {
			scroll = next;
			rebuildButtons();
		}
		return true;
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (int row = 0; row < ROWS; row++) {
			int y = topPos + LIST_Y + row * ROW_HEIGHT;
			graphics.fill(leftPos + 6, y, leftPos + imageWidth - 6, y + ROW_HEIGHT - 1, row % 2 == 0 ? 0xFFB8B8B8 : 0xFFAFAFAF);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		List<ShopView.Entry> offers = menu.view().offers();
		String pages = offers.size() > ROWS ? (scroll + 1) + "-" + Math.min(offers.size(), scroll + ROWS) + "/" + offers.size() : "";
		if (!pages.isEmpty()) {
			graphics.drawString(font, pages, imageWidth - 8 - font.width(pages), 6, 0x606060, false);
		}
		drawClipped(graphics, title, 8, 6, imageWidth - 16 - (pages.isEmpty() ? 0 : font.width(pages) + 6), 0x404040);
		if (offers.isEmpty()) {
			graphics.drawString(font, Component.translatable("sf_shops.gui.no_offers"), 10, LIST_Y + 8, 0x606060, false);
			return;
		}
		for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
			ShopView.Entry entry = offers.get(scroll + row);
			Offer offer = entry.offer();
			int y = LIST_Y + row * ROW_HEIGHT;
			Component status = entry.available() < 0
					? Component.translatable("sf_shops.gui.infinite")
					: entry.outOfStock()
							? Component.translatable("sf_shops.gui.out_of_stock").withStyle(ChatFormatting.RED)
							: Component.translatable("sf_shops.gui.available", entry.available());
			// Estado pegado al boton por la derecha; el precio usa el hueco que queda.
			int statusX = buttonX() - 6 - font.width(status);
			graphics.drawString(font, status, statusX, y + 8, 0x404040, false);
			drawItem(graphics, offer.result(), 10, y + 4, mouseX, mouseY);
			graphics.drawString(font, "→", 32, y + 8, 0x404040, false);
			if (offer.priceType() == Offer.PriceType.MONEY) {
				drawClipped(graphics, Component.literal(entry.moneyText()), 44, y + 8, statusX - 6 - 44, 0x8A6A00);
			} else {
				List<ItemStack> barter = offer.barterItems();
				for (int i = 0; i < barter.size(); i++) {
					drawItem(graphics, barter.get(i), 44 + i * 20, y + 4, mouseX, mouseY);
				}
			}
		}
	}

	/** Objeto con su cantidad y tooltip al pasar el raton. Coordenadas relativas al panel. */
	private void drawItem(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
		graphics.renderItem(stack, x, y);
		graphics.renderItemDecorations(font, stack, x, y);
		int absX = leftPos + x;
		int absY = topPos + y;
		if (mouseX >= absX && mouseX < absX + 16 && mouseY >= absY && mouseY < absY + 16) {
			hoveredStack = stack;
		}
	}

	private ItemStack hoveredStack = ItemStack.EMPTY;

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		hoveredStack = ItemStack.EMPTY;
		super.render(graphics, mouseX, mouseY, partialTick);
		if (!hoveredStack.isEmpty()) {
			graphics.renderTooltip(font, hoveredStack, mouseX, mouseY);
		}
	}
}
