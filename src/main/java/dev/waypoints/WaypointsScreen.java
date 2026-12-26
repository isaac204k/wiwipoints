package dev.waypoints;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

/** Pantalla principal (tecla I): lista de waypoints con búsqueda, filtro y acciones. */
public class WaypointsScreen extends BaseScreen {
	private static final int TOP = 54;
	private static final int ROW_H = 24;

	private List<Waypoint> shown = List.of();
	private Waypoint selected;
	private int scroll;
	private String query = "";
	private boolean currentOnly;
	private boolean confirmDelete;

	private EditBox search;
	private Button edit, duplicate, delete, toggle;

	public WaypointsScreen() {
		super("waypoints.title", null);
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 66) / ROW_H);
	}

	private void filter() {
		shown = Store.view(this.minecraft, query, currentOnly);
		if (selected != null && !shown.contains(selected)) selected = null;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, shown.size() - rows())));
	}

	@Override
	protected void init() {
		int pw = panelWidth(), l = left();
		filter();

		search = new EditBox(this.font, l, 30, pw - 98, 18, tr("search"));
		search.setHint(tr("search"));
		search.setMaxLength(32);
		search.setValue(query);
		search.setResponder(s -> {
			query = s;
			scroll = 0;
			filter();
		});
		addRenderableWidget(search);

		button(tr(currentOnly ? "filter.current" : "filter.all"), l + pw - 94, 29, 94, () -> {
			currentOnly = !currentOnly;
			scroll = 0;
			rebuildWidgets();
		});

		int bw = (pw - 12) / 4;
		int y1 = this.height - 52, y2 = this.height - 28;

		button(tr("new"), l, y1, bw, () -> open(new EditScreen(this, Store.draft(this.minecraft), true)));
		button(tr("here"), l + (bw + 4), y1, bw, this::addHere);
		edit = button(tr("edit"), l + 2 * (bw + 4), y1, bw, () -> {
			if (selected != null) open(new EditScreen(this, selected, false));
		});
		duplicate = button(tr("duplicate"), l + 3 * (bw + 4), y1, bw, () -> {
			if (selected == null) return;
			Store.duplicate(selected, tr("copy_name", selected.name).getString());
			filter();
		});

		delete = button(tr(confirmDelete ? "confirm" : "delete"), l, y2, bw, () -> {
			if (selected == null) return;
			if (!confirmDelete) {
				confirmDelete = true;
				rebuildWidgets();
				return;
			}
			Store.delete(selected);
			selected = null;
			confirmDelete = false;
			filter();
			rebuildWidgets();
		});
		toggle = button(tr(selected != null && !selected.visible ? "show" : "hide"), l + (bw + 4), y2, bw, () -> {
			if (selected == null) return;
			selected.visible = !selected.visible;
			Store.changed();
			rebuildWidgets();
		});
		button(tr("settings"), l + 2 * (bw + 4), y2, bw, () -> open(new SettingsScreen(this)));
		button(tr("close"), l + 3 * (bw + 4), y2, bw, this::onClose);

		refresh();
	}

	private void refresh() {
		boolean has = selected != null;
		edit.active = has;
		duplicate.active = has;
		delete.active = has;
		toggle.active = has;
	}

	private void addHere() {
		Waypoint w = Store.draft(this.minecraft);
		Store.add(w);
		Tracker.markArrived(w.id);
		if (Store.settings().notifyCreate) Hud.notify(tr("notify.created", w.name));
		selected = w;
		filter();
		int idx = shown.indexOf(w);
		if (idx >= 0) scroll = Math.max(0, Math.min(idx, Math.max(0, shown.size() - rows())));
		rebuildWidgets();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		frame(g);
		super.extractRenderState(g);

		int l = left(), pw = panelWidth();
		if (shown.isEmpty()) {
			g.centeredText(this.font, tr(Store.list().isEmpty() ? "no_waypoints" : "no_results"),
					this.width / 2, TOP + 20, Ui.MUTED);
			return;
		}

		String dim = Ui.dimOf(this.minecraft);
		for (int i = 0; i < rows(); i++) {
			int idx = scroll + i;
			if (idx >= shown.size()) break;
			Waypoint w = shown.get(idx);
			int y = TOP + i * ROW_H;

			g.fill(l, y, l + pw, y + 22, w == selected ? Ui.SELECTED : Ui.ROW);

			ItemStack st = Ui.stack(w.icon);
			if (!st.isEmpty()) g.item(st, l + 4, y + 3);
			else g.fill(l + 6, y + 6, l + 16, y + 16, 0xFF000000 | w.color);

			g.text(this.font, Ui.fit(this.font, w.name, pw - 60), l + 26, y + 3,
					w.visible ? Ui.TEXT : Ui.MUTED);

			String info = w.x + " " + w.y + " " + w.z + "  ·  " + Ui.dimName(w.dim).getString();
			if (w.dim.equals(dim)) info += "  ·  " + Ui.dist(Tracker.distance(w));
			g.text(this.font, Ui.fit(this.font, info, pw - 60), l + 26, y + 13, Ui.MUTED);

			g.text(this.font, "●", l + pw - 14, y + 7, w.visible ? Ui.GREEN : Ui.MUTED);
		}

		if (shown.size() > rows()) {
			int to = Math.min(shown.size(), scroll + rows());
			g.centeredText(this.font, tr("showing", scroll + 1, to, shown.size()),
					this.width / 2, this.height - 64, Ui.MUTED);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (super.mouseClicked(e, doubled)) return true;
		if (e.button() != 0) return false;

		int l = left(), pw = panelWidth();
		if (e.x() >= l && e.x() < l + pw && e.y() >= TOP && e.y() < TOP + rows() * ROW_H) {
			int idx = scroll + (int) ((e.y() - TOP) / ROW_H);
			if (idx < shown.size()) {
				selected = shown.get(idx);
				confirmDelete = false;
				if (doubled) {
					open(new EditScreen(this, selected, false));
				} else {
					rebuildWidgets();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		int max = Math.max(0, shown.size() - rows());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (WaypointsClient.openKey.matches(event) && !search.isFocused()) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
