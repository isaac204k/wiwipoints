package dev.waypoints;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Todo lo que se dibuja encima del juego: etiquetas, panel de cercanos y avisos. */
public final class Hud {
	public static final int WIDTH = 160;
	private static final List<Toast> TOASTS = new ArrayList<>();

	private record Toast(Component text, long until) {}

	private Hud() {}

	public static void notify(Component text) {
		if (TOASTS.size() >= 4) TOASTS.remove(0);
		TOASTS.add(new Toast(text, System.currentTimeMillis() + 4000));
	}

	public static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		Store.Settings s = Store.settings();

		if (!(mc.gui.screen() instanceof BaseScreen)) {
			if (s.labels) labels(g, mc, s);
			if (s.hud) panel(g, mc, s, false);
		}
		toasts(g, mc);
	}

	// ---------- avisos ----------

	private static void toasts(GuiGraphicsExtractor g, Minecraft mc) {
		long now = System.currentTimeMillis();
		TOASTS.removeIf(t -> t.until() < now);
		int i = 0;
		for (Toast t : TOASTS) {
			float a = Math.min(1f, (t.until() - now) / 500f);
			int w = mc.font.width(t.text()) + 12;
			int x = (g.guiWidth() - w) / 2;
			int y = 14 + i * 16;
			g.fill(x, y, x + w, y + 14, Ui.alpha(Ui.PANEL, a));
			g.text(mc.font, t.text(), x + 6, y + 3, Ui.alpha(Ui.TEXT, a));
			i++;
		}
	}

	// ---------- etiquetas sobre el mundo (proyectadas al HUD) ----------

	private static void labels(GuiGraphicsExtractor g, Minecraft mc, Store.Settings s) {
		List<Waypoint> list = Store.list();
		if (list.isEmpty()) return;

		Tracker.View v = Tracker.view(g.partialTicks());
		int w = g.guiWidth(), h = g.guiHeight();
		double f = 1.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
		double aspect = (double) w / h;

		double yaw = Math.toRadians(v.yaw()), pitch = Math.toRadians(v.pitch());
		double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
		double fx = -sy * cp, fy = -sp, fz = cy * cp; // adelante
		double rx = -cy, rz = -sy;                    // derecha
		double ux = -sy * sp, uy = cp, uz = cy * sp;  // arriba

		String dim = Ui.dimOf(mc);
		float ls = s.labelScale;

		for (Waypoint wp : list) {
			if (!wp.visible || !wp.dim.equals(dim)) continue;

			double dx = wp.x + 0.5 - v.x(), dy = wp.y + 1.0 - v.y(), dz = wp.z + 0.5 - v.z();
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (s.maxDistance > 0 && dist > s.maxDistance) continue;

			double zc = dx * fx + dy * fy + dz * fz;
			if (zc <= 0.05) continue; // detrás de la cámara
			double xc = dx * rx + dz * rz;
			double yc = dx * ux + dy * uy + dz * uz;

			int px = (int) (w / 2.0 + (xc / zc) * f / aspect * (w / 2.0));
			int py = (int) (h / 2.0 - (yc / zc) * f * (h / 2.0));
			if (px < -100 || px > w + 100 || py < -30 || py > h + 30) continue;

			int color = 0xFF000000 | wp.color;
			boolean focused = Math.abs(px - w / 2) < 70 && Math.abs(py - h / 2) < 50;

			g.pose().pushMatrix();
			g.pose().translate(px, py);
			g.pose().scale(ls, ls);

			boolean iconDrawn = false;
			if (s.icons && !wp.icon.isEmpty()) {
				ItemStack st = Ui.stack(wp.icon);
				if (!st.isEmpty()) {
					g.item(st, -8, -16);
					iconDrawn = true;
				}
			}
			if (!iconDrawn && s.marker) {
				g.fill(-3, -3, 4, 4, 0xFF000000);
				g.fill(-2, -2, 3, 3, color);
			}

			if (!s.focusLabels || focused) {
				String t = s.distance ? wp.name + "  " + Ui.dist(dist) : wp.name;
				g.text(mc.font, t, -mc.font.width(t) / 2, iconDrawn ? 2 : 7, color);
			}
			g.pose().popMatrix();
		}
	}

	// ---------- panel de cercanos ----------

	/** Dibuja el panel de waypoints cercanos. preview = true dentro de "Mover HUD". */
	public static void panel(GuiGraphicsExtractor g, Minecraft mc, Store.Settings s, boolean preview) {
		List<Waypoint> rows = Store.nearest(mc, s.rows);
		if (rows.isEmpty() && !preview) return;

		int rowH = 12;
		int height = 16 + Math.max(1, rows.size()) * rowH + 2;
		int x = Math.max(0, g.guiWidth() - Math.round(WIDTH * s.scale) - s.right);

		g.pose().pushMatrix();
		g.pose().translate(x, s.top);
		g.pose().scale(s.scale, s.scale);

		g.fill(0, 0, WIDTH, height, Ui.alpha(Ui.PANEL, s.opacity));
		g.text(mc.font, Component.translatable("waypoints.hud.title"), 6, 4, Ui.ACCENT);

		if (rows.isEmpty()) {
			g.text(mc.font, Component.translatable("waypoints.hud.empty"), 6, 18, Ui.MUTED);
		}

		Tracker.View v = Tracker.view(g.partialTicks());
		for (int i = 0; i < rows.size(); i++) {
			Waypoint w = rows.get(i);
			int y = 16 + i * rowH;

			ItemStack st = s.icons ? Ui.stack(w.icon) : ItemStack.EMPTY;
			if (!st.isEmpty()) {
				g.pose().pushMatrix();
				g.pose().translate(4, y);
				g.pose().scale(0.625f, 0.625f);
				g.item(st, 0, 0);
				g.pose().popMatrix();
			} else {
				g.fill(5, y + 2, 11, y + 8, 0xFF000000 | w.color);
			}

			String right = Ui.arrow(v.yaw(), w.x + 0.5 - v.x(), w.z + 0.5 - v.z())
					+ " " + Ui.dist(Tracker.distance(w));
			int rw = mc.font.width(right);
			g.text(mc.font, Ui.fit(mc.font, w.name, WIDTH - 24 - rw - 8), 16, y + 1, 0xFF000000 | w.color);
			g.text(mc.font, right, WIDTH - 6 - rw, y + 1, Ui.MUTED);
		}
		g.pose().popMatrix();
	}
}
