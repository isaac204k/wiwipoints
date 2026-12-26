package dev.waypoints;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Catálogo de objetos para elegir el icono de un waypoint. */
public class IconScreen extends BaseScreen {
	private static final int CELL = 22;
	private static final int TOP = 54;

	private record Entry(ItemStack stack, String id, String name, String search) {}

	private final Consumer<String> onPick;
	private final List<Entry> all = new ArrayList<>();
	private List<Entry> shown = new ArrayList<>();
	private String query = "";
	private int scroll;
	private double mx = -1, my = -1;

	public IconScreen(Screen parent, Consumer<String> onPick) {
		super("waypoints.icon_title", parent);
		this.onPick = onPick;
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) continue;
			ItemStack st = new ItemStack(item);
			String id = Ui.itemId(item);
			String nm = st.getHoverName().getString();
			all.add(new Entry(st, id, nm, (nm + " " + id).toLowerCase(Locale.ROOT)));
		}
		shown = new ArrayList<>(all);
	}

	private int cols() {
		return Math.max(1, panelWidth() / CELL);
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 54) / CELL);
	}

	private void filter() {
		String q = query.trim().toLowerCase(Locale.ROOT);
		shown = new ArrayList<>();
		for (Entry e : all) if (q.isEmpty() || e.search().contains(q)) shown.add(e);
		scroll = 0;
	}

	@Override
	protected void init() {
		int pw = panelWidth(), l = left();
		EditBox search = new EditBox(this.font, l, 30, pw, 18, tr("search_item"));
		search.setHint(tr("search_item"));
		search.setMaxLength(32);
		search.setValue(query);
		search.setResponder(s -> {
			query = s;
			filter();
		});
		addRenderableWidget(search);
		setInitialFocus(search);

		button(tr("back"), l, this.height - 28, pw, this::onClose);
	}

	private Entry at(double x, double y) {
		int l = left();
		if (x < l || y < TOP) return null;
		int c = (int) ((x - l) / CELL), r = (int) ((y - TOP) / CELL);
		if (c >= cols() || r >= rows()) return null;
		int idx = (scroll + r) * cols() + c;
		return idx >= 0 && idx < shown.size() ? shown.get(idx) : null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		frame(g);
		super.extractRenderState(g);

		int l = left(), cols = cols();
		if (shown.isEmpty()) {
			g.centeredText(this.font, tr("no_results"), this.width / 2, TOP + 20, Ui.MUTED);
			return;
		}

		Entry hover = at(mx, my);
		for (int r = 0; r < rows(); r++) {
			for (int c = 0; c < cols; c++) {
				int idx = (scroll + r) * cols + c;
				if (idx >= shown.size()) break;
				Entry e = shown.get(idx);
				int x = l + c * CELL, y = TOP + r * CELL;
				if (e == hover) g.fill(x, y, x + CELL - 2, y + CELL - 2, Ui.SELECTED);
				else g.fill(x, y, x + CELL - 2, y + CELL - 2, Ui.ROW);
				g.item(e.stack(), x + 2, y + 2);
			}
		}
		if (hover != null) {
			g.centeredText(this.font, hover.name() + "  (" + hover.id() + ")",
					this.width / 2, this.height - 44, Ui.TEXT);
		}
	}

	@Override
	public void mouseMoved(double x, double y) {
		mx = x;
		my = y;
		super.mouseMoved(x, y);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (super.mouseClicked(e, doubled)) return true;
		if (e.button() != 0) return false;
		Entry hit = at(e.x(), e.y());
		if (hit != null) {
			onPick.accept(hit.id());
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		int totalRows = (shown.size() + cols() - 1) / cols();
		int max = Math.max(0, totalRows - rows());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
		return true;
	}
}
