package dev.ingamebrowser.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Loaded on a dedicated server as well. The client classes stay unloaded there:
 * the branch below is the only reference, and it does not run when the dist is not the client.
 */
@Mod(IngameBrowserMod.MOD_ID)
public final class IngameBrowserMod {
	public static final String MOD_ID = "ingame-browser";

	public IngameBrowserMod() {
		if (FMLEnvironment.dist != Dist.CLIENT) {
			return;
		}
		IngameBrowserClient.init(FMLJavaModLoadingContext.get().getModEventBus());
	}
}
