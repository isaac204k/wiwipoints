package dev.waypoints;

import com.mojang.logging.LogUtils;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public class WaypointsClient implements ClientModInitializer {
	public static final String ID = "waypoints";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static KeyMapping openKey;
	public static KeyMapping addKey;

	@Override
	public void onInitializeClient() {
		Store.load();

		// Desde la 26.3 las teclas usan códigos físicos SDL: 12 = I, 5 = B.
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.waypoints.open", 12, category));
		addKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.waypoints.add", 5, category));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "hud"), Hud::render);

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
			Tracker.clear();
			Store.enterWorld(client);
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			Tracker.clear();
			Store.leaveWorld();
		}));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Store.save());
	}

	private void onTick(Minecraft mc) {
		Tracker.tick(mc);
		Store.tick();

		while (openKey.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(new WaypointsScreen());
		}
		while (addKey.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) quickAdd(mc);
		}
	}

	private static void quickAdd(Minecraft mc) {
		Waypoint w = Store.draft(mc);
		Store.add(w);
		Tracker.markArrived(w.id);
		if (Store.settings().notifyCreate) {
			Hud.notify(Component.translatable("waypoints.notify.created", w.name));
		}
	}
}
