package dev.waypoints;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Base de todas las pantallas del mod: panel central, botones y navegación atrás. */
public abstract class BaseScreen extends Screen {
	protected final Screen parent;

	protected BaseScreen(String titleKey, Screen parent) {
		super(Component.translatable(titleKey));
		this.parent = parent;
	}

	protected Component tr(String key, Object... args) {
		return Component.translatable("waypoints." + key, args);
	}

	protected Button button(Component text, int x, int y, int w, Runnable action) {
		return addRenderableWidget(Button.builder(text, b -> action.run()).bounds(x, y, w, 20).build());
	}

	protected void open(Screen screen) {
		this.minecraft.gui.setScreen(screen);
	}

	protected int panelWidth() {
		return Math.min(320, this.width - 20);
	}

	protected int left() {
		return (this.width - panelWidth()) / 2;
	}

	/** Fondo del panel y título. Se llama ANTES de super.extractRenderState. */
	protected void frame(GuiGraphicsExtractor g) {
		g.fill(left() - 8, 24, left() + panelWidth() + 8, this.height - 12, Ui.PANEL);
		g.centeredText(this.font, this.title, this.width / 2, 10, Ui.ACCENT);
	}

	@Override
	public void onClose() {
		Store.save();
		if (parent != null) open(parent);
		else super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
