package dev.waypoints;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Ajustes: interruptores y valores que se cambian pulsando. */
public class SettingsScreen extends BaseScreen {
	private static final float[] SCALES = {0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
	private static final float[] OPACITIES = {0.2f, 0.4f, 0.6f, 0.8f, 1.0f};
	private static final int[] DISTANCES = {0, 100, 250, 500, 1000, 2500};
	private static final int[] ROWS = {3, 5, 8, 12};

	private int slot;

	public SettingsScreen(Screen parent) {
		super("waypoints.settings_title", parent);
	}

	private int cols() {
		return this.height >= 280 ? 2 : 3;
	}

	@Override
	protected int panelWidth() {
		return Math.min(cols() == 3 ? 450 : 330, this.width - 20);
	}

	private void add(Component text, Runnable action) {
		int cols = cols(), pw = panelWidth();
		int w = (pw - (cols - 1) * 4) / cols;
		int x = left() + (slot % cols) * (w + 4);
		int y = 34 + (slot / cols) * 22;
		button(text, x, y, w, () -> {
			action.run();
			Store.changed();
			rebuildWidgets();
		});
		slot++;
	}

	private void toggle(String key, BooleanSupplier get, Runnable flip) {
		add(tr("setting." + key).copy().append(": ").append(tr(get.getAsBoolean() ? "yes" : "no")), flip);
	}

	private static float next(float[] vals, float cur) {
		for (int i = 0; i < vals.length; i++) {
			if (Math.abs(vals[i] - cur) < 0.001f) return vals[(i + 1) % vals.length];
		}
		return vals[0];
	}

	private static int next(int[] vals, int cur) {
		for (int i = 0; i < vals.length; i++) {
			if (vals[i] == cur) return vals[(i + 1) % vals.length];
		}
		return vals[0];
	}

	@Override
	protected void init() {
		Store.Settings s = Store.settings();
		slot = 0;

		toggle("hud", () -> s.hud, () -> s.hud = !s.hud);
		toggle("labels", () -> s.labels, () -> s.labels = !s.labels);
		toggle("distance", () -> s.distance, () -> s.distance = !s.distance);
		toggle("marker", () -> s.marker, () -> s.marker = !s.marker);
		toggle("icons", () -> s.icons, () -> s.icons = !s.icons);
		toggle("focus", () -> s.focusLabels, () -> s.focusLabels = !s.focusLabels);
		toggle("death", () -> s.deathWaypoint, () -> s.deathWaypoint = !s.deathWaypoint);
		toggle("notify_arrival", () -> s.notifyArrival, () -> s.notifyArrival = !s.notifyArrival);
		toggle("notify_create", () -> s.notifyCreate, () -> s.notifyCreate = !s.notifyCreate);

		add(tr("setting.sort." + s.sort), () -> s.sort = (s.sort + 1) % 3);
		add(tr("setting.scale", Math.round(s.scale * 100)), () -> s.scale = next(SCALES, s.scale));
		add(tr("setting.label_scale", Math.round(s.labelScale * 100)),
				() -> s.labelScale = next(SCALES, s.labelScale));
		add(tr("setting.opacity", Math.round(s.opacity * 100)), () -> s.opacity = next(OPACITIES, s.opacity));
		add(s.maxDistance == 0 ? tr("setting.max_distance.off") : tr("setting.max_distance", s.maxDistance),
				() -> s.maxDistance = next(DISTANCES, s.maxDistance));
		add(tr("setting.rows", s.rows), () -> s.rows = next(ROWS, s.rows));

		int pw = panelWidth(), l = left(), bw = (pw - 8) / 3, y = this.height - 28;
		button(tr("setting.move"), l, y, bw, () -> open(new MoveHudScreen(this)));
		button(tr("setting.reset_position"), l + bw + 4, y, bw, () -> {
			s.right = 6;
			s.top = 6;
			Store.changed();
		});
		button(tr("back"), l + 2 * (bw + 4), y, bw, this::onClose);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		frame(g);
		super.extractRenderState(g);
	}
}
