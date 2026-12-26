package dev.waypoints;

/** Un waypoint guardado. Los campos públicos se serializan con Gson. */
public final class Waypoint {
	public String id = "";
	public String name = "Waypoint";
	public int x, y, z;
	/** "overworld", "the_nether", "the_end" o el texto crudo de otra dimensión. */
	public String dim = "overworld";
	public int color = 0xFFFFFF;
	/** Id de objeto usado como icono, p. ej. "minecraft:diamond". Vacío = sin icono. */
	public String icon = "";
	public boolean visible = true;
	/** true = waypoint automático de muerte (solo existe uno). */
	public boolean death = false;
	public long created = 0L;
}
