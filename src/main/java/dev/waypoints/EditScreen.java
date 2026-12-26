package dev.waypoints;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Crear / editar un waypoint: nombre, coordenadas, dimensión, color, icono y visibilidad. */
public class EditScreen extends BaseScreen {
	private final Waypoint wp;
	private final boolean isNew;

	private String name, xs, ys, zs, dim, icon;
	private int color;
	private boolean visible;

	public EditScreen(Screen parent, Waypoint wp, boolean isNew) {
		super("waypoints.edit_title", parent);
		this.wp = wp;
		this.isNew = isNew;
		this.name = wp.name;
		this.xs = String.valueOf(wp.x);
		this.ys = String.valueOf(wp.y);
		this.zs = String.valueOf(wp.z);
		this.dim = wp.dim;
		this.icon = wp.icon;
		this.color = wp.color;
		this.visible = wp.visible;
	}

	private EditBox box(int x, int y, int w, String value, Consumer<String> sink, boolean numeric) {
		EditBox b = new EditBox(this.font, x, y, w, 18, Component.empty());
		b.setMaxLength(numeric ? 9 : 32);
		b.setValue(value);
		b.setResponder(s -> {
			if (numeric) {
				String clean = s.replaceAll("[^0-9-]", "");
				if (!clean.equals(s)) {
					b.setValue(clean); // vuelve a llamar a este responder ya limpio
					return;
				}
			}
			sink.accept(s);
		});
		addRenderableWidget(b);
		return b;
	}

	private int sx(int i) {
		return left() + (i % 8) * 20;
	}

	private int sy(int i) {
		return 138 + (i / 8) * 20;
	}

	@Override
	protected void init() {
		int pw = panelWidth(), l = left();
		int w3 = (pw - 8) / 3;

		EditBox nameBox = box(l, 40, pw, name, s -> name = s, false);
		setInitialFocus(nameBox);

		box(l, 76, w3, xs, s -> xs = s, true);
		box(l + w3 + 4, 76, w3, ys, s -> ys = s, true);
		box(l + 2 * (w3 + 4), 76, w3, zs, s -> zs = s, true);

		button(tr("dimension", Ui.dimName(dim)), l, 102, pw / 2 - 2, () -> {
			int i = Ui.DIMS.indexOf(dim);
			dim = Ui.DIMS.get((i + 1) % Ui.DIMS.size());
			rebuildWidgets();
		});
		button(tr("use_position"), l + pw / 2 + 2, 102, pw / 2 - 2, () -> {
			var p = this.minecraft.player;
			if (p == null) return;
			xs = String.valueOf((int) Math.floor(p.getX()));
			ys = String.valueOf((int) Math.floor(p.getY()));
			zs = String.valueOf((int) Math.floor(p.getZ()));
			dim = Ui.dimOf(this.minecraft);
			rebuildWidgets();
		});

		int b3 = (pw - 8) / 3;
		button(tr("choose_icon"), l, 198, b3, () -> open(new IconScreen(this, id -> icon = id)));
		button(tr("clear_icon"), l + b3 + 4, 198, b3, () -> {
			icon = "";
			rebuildWidgets();
		});
		button(tr("visible").copy().append(": ").append(tr(visible ? "yes" : "no")),
				l + 2 * (b3 + 4), 198, b3, () -> {
					visible = !visible;
					rebuildWidgets();
				});

		button(tr("save"), l, this.height - 28, pw / 2 - 2, this::save);
		button(tr("cancel"), l + pw / 2 + 2, this.height - 28, pw / 2 - 2, this::onClose);
	}

	private void save() {
		String n = name.trim();
		wp.name = n.isEmpty() ? "Waypoint" : n;
		wp.x = Ui.parse(xs, wp.x);
		wp.y = Ui.parse(ys, wp.y);
		wp.z = Ui.parse(zs, wp.z);
		wp.dim = dim;
		wp.color = color;
		wp.icon = icon;
		wp.visible = visible;
		if (isNew) {
			Store.add(wp);
			Tracker.markArrived(wp.id);
		}
		Store.changed();
		onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		frame(g);
		super.extractRenderState(g);
		int l = left();

		g.text(this.font, tr("name"), l, 30, Ui.MUTED);
		g.text(this.font, "X", l, 66, Ui.MUTED);
		g.text(this.font, "Y", l + (panelWidth() - 8) / 3 + 4, 66, Ui.MUTED);
		g.text(this.font, "Z", l + 2 * ((panelWidth() - 8) / 3 + 4), 66, Ui.MUTED);
		g.text(this.font, tr("color"), l, 127, Ui.MUTED);

		for (int i = 0; i < Ui.PALETTE.length; i++) {
			int x = sx(i), y = sy(i);
			boolean on = Ui.PALETTE[i] == color;
			g.fill(x - 1, y - 1, x + 19, y + 19, on ? Ui.TEXT : 0xFF000000);
			g.fill(x, y, x + 18, y + 18, 0xFF000000 | Ui.PALETTE[i]);
		}

		g.text(this.font, tr("icon"), l, 183, Ui.MUTED);
		ItemStack st = Ui.stack(icon);
		if (!st.isEmpty()) {
			g.item(st, l + 40, 178);
			g.text(this.font, Ui.fit(this.font, Ui.itemName(icon), panelWidth() - 70), l + 60, 183, Ui.TEXT);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (super.mouseClicked(e, doubled)) return true;
		if (e.button() != 0) return false;
		for (int i = 0; i < Ui.PALETTE.length; i++) {
			if (e.x() >= sx(i) && e.x() < sx(i) + 18 && e.y() >= sy(i) && e.y() < sy(i) + 18) {
				color = Ui.PALETTE[i];
				return true;
			}
		}
		return false;
	}
}
