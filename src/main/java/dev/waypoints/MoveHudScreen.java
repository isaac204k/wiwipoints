package dev.waypoints;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Arrastra el panel de cercanos a donde quieras. */
public class MoveHudScreen extends BaseScreen {
	public MoveHudScreen(Screen parent) {
		super("waypoints.move_title", parent);
	}

	@Override
	protected void init() {
		button(tr("back"), this.width / 2 - 60, this.height - 28, 120, this::onClose);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		g.centeredText(this.font, tr("move_help"), this.width / 2, this.height / 2, Ui.TEXT);
		Hud.panel(g, this.minecraft, Store.settings(), true);
	}

	private void place(double x, double y) {
		Store.Settings s = Store.settings();
		int pw = Math.round(Hud.WIDTH * s.scale);
		s.right = Math.max(0, Math.min(this.width - pw, this.width - (int) x - pw / 2));
		s.top = Math.max(0, Math.min(this.height - 40, (int) y - 8));
		Store.changed();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (super.mouseClicked(e, doubled)) return true;
		if (e.button() != 0) return false;
		place(e.x(), e.y());
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (e.button() != 0) return super.mouseDragged(e, dx, dy);
		place(e.x(), e.y());
		return true;
	}
}
