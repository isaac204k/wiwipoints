package dev.waypoints;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

/** Datos del mod: ajustes + waypoints de cada mundo. Un único JSON con copia de seguridad. */
public final class Store {
	public static final class Settings {
		public boolean hud = true;
		public boolean labels = true;
		public boolean distance = true;
		public boolean marker = true;
		public boolean icons = true;
		public boolean focusLabels = false;
		public boolean deathWaypoint = true;
		public boolean notifyArrival = true;
		public boolean notifyCreate = true;
		public float scale = 1.0f;
		public float labelScale = 1.0f;
		public float opacity = 1.0f;
		public int right = 6;
		public int top = 6;
		public int sort = 0;
		public int maxDistance = 0;
		public int rows = 5;
	}

	public static final class Data {
		public Settings settings = new Settings();
		public Map<String, List<Waypoint>> worlds = new LinkedHashMap<>();
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("waypoints.json");
	private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("waypoints.json.bak");

	public static Data data = new Data();
	private static String world = null;
	private static boolean dirty = false;
	private static boolean canSave = true;
	private static int ticks = 0;

	private Store() {}

	// ---------- carga / guardado ----------

	public static void load() {
		Data loaded = null;
		if (Files.exists(FILE)) {
			loaded = read(FILE);
			if (loaded == null && Files.exists(BACKUP)) loaded = read(BACKUP);
			if (loaded == null) {
				// Archivo ilegible: lo apartamos en vez de borrarlo.
				try {
					Files.move(FILE, FILE.resolveSibling("waypoints.json.corrupt-" + System.currentTimeMillis()),
							StandardCopyOption.REPLACE_EXISTING);
				} catch (Exception e) {
					canSave = false; // no sobrescribir lo que no hemos podido apartar
				}
			}
		}
		if (loaded != null) data = loaded;
		fix();
	}

	private static Data read(Path p) {
		try {
			return GSON.fromJson(Files.readString(p), Data.class);
		} catch (Exception e) {
			WaypointsClient.LOGGER.warn("No se pudo leer {}", p, e);
			return null;
		}
	}

	private static void fix() {
		if (data == null) data = new Data();
		if (data.settings == null) data.settings = new Settings();
		if (data.worlds == null) data.worlds = new LinkedHashMap<>();
		for (List<Waypoint> list : data.worlds.values()) {
			list.removeIf(w -> w == null);
			for (Waypoint w : list) {
				if (w.id == null || w.id.isEmpty()) w.id = newId();
				if (w.name == null) w.name = "Waypoint";
				if (w.dim == null) w.dim = "overworld";
				if (w.icon == null) w.icon = "";
			}
		}
	}

	public static synchronized void save() {
		if (!canSave) return;
		try {
			Files.createDirectories(FILE.getParent());
			if (Files.exists(FILE)) Files.copy(FILE, BACKUP, StandardCopyOption.REPLACE_EXISTING);
			Path tmp = FILE.resolveSibling("waypoints.json.tmp");
			Files.writeString(tmp, GSON.toJson(data));
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
			dirty = false;
			ticks = 0;
		} catch (Exception e) {
			WaypointsClient.LOGGER.error("No se pudo guardar waypoints.json", e);
		}
	}

	public static void changed() {
		dirty = true;
	}

	/** Autoguardado cada 5 s si hay cambios. */
	public static void tick() {
		if (!dirty) {
			ticks = 0;
			return;
		}
		if (++ticks >= 100) save();
	}

	// ---------- mundo actual ----------

	public static void enterWorld(Minecraft mc) {
		String raw;
		var server = mc.getSingleplayerServer();
		if (server != null) {
			Path fn = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
			raw = "sp_" + fn;
		} else if (mc.getCurrentServer() != null) {
			raw = "mp_" + mc.getCurrentServer().ip.toLowerCase(Locale.ROOT);
		} else {
			raw = "unknown";
		}
		world = raw;
		data.worlds.computeIfAbsent(world, k -> new ArrayList<>());
	}

	public static void leaveWorld() {
		save();
		world = null;
	}

	public static Settings settings() {
		return data.settings;
	}

	public static List<Waypoint> list() {
		if (world == null) return new ArrayList<>();
		return data.worlds.computeIfAbsent(world, k -> new ArrayList<>());
	}

	// ---------- operaciones ----------

	public static String newId() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	/** Waypoint nuevo (sin guardar aún) en la posición del jugador. */
	public static Waypoint draft(Minecraft mc) {
		Waypoint w = new Waypoint();
		w.id = newId();
		w.name = Component.translatable("waypoints.default_name", list().size() + 1).getString();
		if (mc.player != null) {
			w.x = (int) Math.floor(mc.player.getX());
			w.y = (int) Math.floor(mc.player.getY());
			w.z = (int) Math.floor(mc.player.getZ());
		}
		w.dim = Ui.dimOf(mc);
		w.color = Ui.PALETTE[list().size() % Ui.PALETTE.length];
		w.created = System.currentTimeMillis();
		return w;
	}

	public static void add(Waypoint w) {
		list().add(w);
		changed();
	}

	public static void duplicate(Waypoint src, String name) {
		Waypoint w = new Waypoint();
		w.id = newId();
		w.name = name;
		w.x = src.x;
		w.y = src.y;
		w.z = src.z;
		w.dim = src.dim;
		w.color = src.color;
		w.icon = src.icon;
		w.visible = src.visible;
		w.created = System.currentTimeMillis();
		List<Waypoint> l = list();
		l.add(Math.min(l.indexOf(src) + 1, l.size()), w);
		changed();
	}

	public static void delete(Waypoint w) {
		list().remove(w);
		changed();
	}

	/** Lista filtrada por texto/dimensión y ordenada según los ajustes. */
	public static List<Waypoint> view(Minecraft mc, String query, boolean currentOnly) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		String dim = Ui.dimOf(mc);
		List<Waypoint> out = new ArrayList<>();
		for (Waypoint w : list()) {
			if (currentOnly && !w.dim.equals(dim)) continue;
			if (!q.isEmpty() && !w.name.toLowerCase(Locale.ROOT).contains(q)) continue;
			out.add(w);
		}
		if (data.settings.sort == 1) {
			out.sort(Comparator.comparing((Waypoint w) -> w.name.toLowerCase(Locale.ROOT)));
		} else if (data.settings.sort == 2) {
			out.sort(Comparator.comparingDouble(
					(Waypoint w) -> w.dim.equals(dim) ? Tracker.distance(w) : Double.MAX_VALUE));
		}
		return out;
	}

	/** Los n waypoints visibles más cercanos en la dimensión actual. */
	public static List<Waypoint> nearest(Minecraft mc, int n) {
		String dim = Ui.dimOf(mc);
		int max = data.settings.maxDistance;
		List<Waypoint> out = new ArrayList<>();
		for (Waypoint w : list()) {
			if (!w.visible || !w.dim.equals(dim)) continue;
			if (max > 0 && Tracker.distance(w) > max) continue;
			out.add(w);
		}
		out.sort(Comparator.comparingDouble(Tracker::distance));
		return out.size() > n ? new ArrayList<>(out.subList(0, n)) : out;
	}
}
