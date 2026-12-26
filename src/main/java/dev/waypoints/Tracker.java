package dev.waypoints;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Sigue al jugador cada tick: posición suavizada para el HUD, muerte y aviso de llegada. */
public final class Tracker {
	/** Vista de cámara interpolada. */
	public record View(double x, double y, double z, float yaw, float pitch) {}

	private static final double ARRIVE = 6.0;
	private static final Set<String> ARRIVED = new HashSet<>();

	private static double px, py, pz, cx, cy, cz;
	private static float pyaw, ppitch, cyaw, cpitch;
	private static boolean ready = false;
	private static boolean wasDead = false;
	private static int ticks = 0;

	private Tracker() {}

	public static void clear() {
		ARRIVED.clear();
		ready = false;
		wasDead = false;
	}

	public static void markArrived(String id) {
		ARRIVED.add(id);
	}

	public static void tick(Minecraft mc) {
		var p = mc.player;
		if (p == null || mc.level == null) {
			ready = false;
			wasDead = false;
			return;
		}

		px = cx;
		py = cy;
		pz = cz;
		pyaw = cyaw;
		ppitch = cpitch;
		cx = p.getX();
		cy = p.getY() + p.getEyeHeight();
		cz = p.getZ();
		cyaw = p.getYRot();
		cpitch = p.getXRot();

		double jump = Math.abs(cx - px) + Math.abs(cy - py) + Math.abs(cz - pz);
		if (!ready || jump > 16) { // primer tick o teletransporte: sin interpolar
			px = cx;
			py = cy;
			pz = cz;
			pyaw = cyaw;
			ppitch = cpitch;
			ready = true;
		}

		// Muerte
		boolean dead = p.getHealth() <= 0.0f;
		if (dead && !wasDead) onDeath(mc);
		wasDead = dead;

		// Llegada (cada 5 ticks)
		if (++ticks % 5 == 0) checkArrival(mc);
	}

	private static void onDeath(Minecraft mc) {
		Store.Settings s = Store.settings();
		if (!s.deathWaypoint) return;
		Store.list().removeIf(w -> w.death);
		Waypoint w = Store.draft(mc);
		w.name = Component.translatable("waypoints.death_name").getString();
		w.color = 0xFF5555;
		w.icon = "minecraft:skeleton_skull";
		w.death = true;
		Store.add(w);
		markArrived(w.id);
		Hud.notify(Component.translatable("waypoints.notify.death"));
	}

	private static void checkArrival(Minecraft mc) {
		Store.Settings s = Store.settings();
		String dim = Ui.dimOf(mc);
		for (Waypoint w : Store.list()) {
			if (!w.visible || !w.dim.equals(dim)) continue;
			double d = distance(w);
			if (d <= ARRIVE) {
				if (ARRIVED.add(w.id) && s.notifyArrival) {
					Hud.notify(Component.translatable("waypoints.notify.arrived", w.name));
				}
			} else if (d > ARRIVE * 3) {
				ARRIVED.remove(w.id);
			}
		}
	}

	/** Distancia (en bloques) del jugador a un waypoint. */
	public static double distance(Waypoint w) {
		double dx = w.x + 0.5 - cx, dy = w.y + 0.5 - cy, dz = w.z + 0.5 - cz;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public static View view(float pt) {
		float dyaw = (float) (((cyaw - pyaw + 540.0) % 360.0) - 180.0);
		return new View(
				px + (cx - px) * pt,
				py + (cy - py) * pt,
				pz + (cz - pz) * pt,
				pyaw + dyaw * pt,
				ppitch + (cpitch - ppitch) * pt);
	}
}
