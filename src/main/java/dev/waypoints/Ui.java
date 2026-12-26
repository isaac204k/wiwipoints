package dev.waypoints;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Colores y utilidades compartidas por pantallas y HUD. */
public final class Ui {
	public static final int PANEL = 0xD0101018;
	public static final int ROW = 0x30FFFFFF;
	public static final int SELECTED = 0x704A90E2;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int MUTED = 0xFF9A9AA8;
	public static final int ACCENT = 0xFFFFD166;
	public static final int GREEN = 0xFF6BE675;
	public static final int RED = 0xFFFF6B6B;

	/** Paleta de colores de waypoint (RGB). */
	public static final int[] PALETTE = {
			0xFFFFFF, 0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x00AA00, 0x55FFFF, 0x00AAAA,
			0x5555FF, 0xAA55FF, 0xFF55FF, 0xFF8FB1, 0xA0522D, 0xAAAAAA, 0x555555, 0x1E90FF
	};

	public static final List<String> DIMS = List.of("overworld", "the_nether", "the_end");
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
	private static final Map<String, ItemStack> STACKS = new HashMap<>();

	private Ui() {}

	/** Multiplica el alfa de un color ARGB por a (0..1). */
	public static int alpha(int argb, float a) {
		int al = Math.max(0, Math.min(255, Math.round((argb >>> 24) * a)));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	public static String dist(double d) {
		if (d < 1000) return (int) d + " m";
		return String.format(Locale.ROOT, "%.1f km", d / 1000.0);
	}

	/** Dimensión actual del jugador normalizada a un id corto. */
	public static String dimOf(Minecraft mc) {
		if (mc.level == null) return "overworld";
		String raw = mc.level.dimension().toString();
		if (raw.contains("the_nether")) return "the_nether";
		if (raw.contains("the_end")) return "the_end";
		if (raw.contains("overworld")) return "overworld";
		return raw;
	}

	public static Component dimName(String dim) {
		String k = Ui.DIMS.contains(dim) ? dim : "other";
		return Component.translatable("waypoints.dim." + k);
	}

	public static int parse(String s, int def) {
		try {
			return Integer.parseInt(s.trim());
		} catch (Exception e) {
			return def;
		}
	}

	public static String fit(Font font, String s, int width) {
		if (font.width(s) <= width) return s;
		return font.plainSubstrByWidth(s, Math.max(0, width - font.width("…"))) + "…";
	}

	/** Flecha que indica hacia dónde está el objetivo respecto a donde miras. */
	public static String arrow(double yawDeg, double dx, double dz) {
		double yaw = Math.toRadians(yawDeg);
		double fw = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
		double rt = dx * -Math.cos(yaw) + dz * -Math.sin(yaw);
		double a = Math.toDegrees(Math.atan2(rt, fw));
		int idx = (int) Math.round(a / 45.0);
		return ARROWS[((idx % 8) + 8) % 8];
	}

	public static String itemId(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static ItemStack stack(String id) {
		if (id == null || id.isEmpty()) return ItemStack.EMPTY;
		return STACKS.computeIfAbsent(id, k -> {
			Identifier ident = Identifier.tryParse(k);
			if (ident == null) return ItemStack.EMPTY;
			Item item = BuiltInRegistries.ITEM.getValue(ident);
			return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
		});
	}

	public static String itemName(String id) {
		ItemStack s = stack(id);
		return s.isEmpty() ? "" : s.getHoverName().getString();
	}
}
