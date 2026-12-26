package net.vowless.mocapcreate;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;

public class MocapCreateFabric implements ModInitializer
{
	private static final ResourceLocation AFTER_MOCAP = new ResourceLocation(MocapCreate.MOD_ID, "after_mocap");

	@Override public void onInitialize()
	{
		MocapCreate.init();
		ServerTickEvents.END_SERVER_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_MOCAP);
		ServerTickEvents.END_SERVER_TICK.register(AFTER_MOCAP, (server) -> ContraptionPlayback.onEndTick());
		ServerLifecycleEvents.SERVER_STOPPED.register((server) -> ContraptionPlayback.onServerStop());
	}
}
