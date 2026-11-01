package com.skyframework.shops.client;

import com.skyframework.shops.menu.AbstractShopMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Base de las pantallas: fondo estilo inventario vanilla dibujado por codigo y una linea de mensajes abajo. */
public abstract class ShopScreenBase<M extends AbstractShopMenu> extends AbstractContainerScreen<M> {
	private static final int MESSAGE_TICKS = 80;

	private Component message;
	private int messageTicks;

	protected ShopScreenBase(M menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	/** La tienda ha cambiado (compra, edicion del dueno...). */
	public void onViewUpdated() {
	}

	public void showMessage(Component text) {
		message = text;
		messageTicks = MESSAGE_TICKS;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (messageTicks > 0) {
			messageTicks--;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		if (messageTicks > 0 && message != null) {
			int width = font.width(message);
			int x = leftPos + (imageWidth - width) / 2;
			int y = topPos + imageHeight + 4;
			graphics.fill(x - 4, y - 3, x + width + 4, y + 11, 0xC0000000);
			graphics.drawString(font, message, x, y, 0xFFFFFF, true);
		}
		renderTooltip(graphics, mouseX, mouseY);
	}

	/** Texto recortado con "..." si no cabe en maxWidth. Coordenadas relativas al panel (dentro de renderLabels). */
	protected void drawClipped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
		if (font.width(text) <= maxWidth) {
			graphics.drawString(font, text, x, y, color, false);
			return;
		}
		FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("...")));
		graphics.drawString(font, Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("..."))), x, y, color, false);
	}

	/** Panel con borde, como los inventarios de vanilla. */
	protected static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
		graphics.fill(x + 1, y + 1, x + width - 2, y + 2, 0xFFFFFFFF);
		graphics.fill(x + 1, y + 1, x + 2, y + height - 2, 0xFFFFFFFF);
		graphics.fill(x + 2, y + height - 2, x + width - 1, y + height - 1, 0xFF555555);
		graphics.fill(x + width - 2, y + 2, x + width - 1, y + height - 1, 0xFF555555);
	}

	/** Hueco de ranura de 18x18 en (x, y) = esquina de la ranura - 1. */
	protected static void drawSlot(GuiGraphics graphics, int x, int y) {
		graphics.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
		graphics.fill(x, y, x + 17, y + 1, 0xFF373737);
		graphics.fill(x, y, x + 1, y + 17, 0xFF373737);
		graphics.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
		graphics.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
	}

	/** Dibuja el hueco de todas las ranuras del menu. */
	protected void drawAllSlots(GuiGraphics graphics) {
		for (Slot slot : menu.slots) {
			drawSlot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1);
		}
	}
}
