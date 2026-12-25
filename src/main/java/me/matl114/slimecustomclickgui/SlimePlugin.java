package me.matl114.slimecustomclickgui;

import me.matl114.hacks.MainTasks;
import me.matl114.plugins.SlimefunHelperPlugin;
import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.versioned.ModVersion;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public final class SlimePlugin implements SlimefunHelperPlugin {
    public static final String MOD_ID = "slime-custom-clickgui";

    @Override
    public void onConfigBootstrap() {}

    @Override
    public void onListenerBootstrap() {}

    @Override
    public void onModuleBootstrap() {
        MainTasks.getModuleManager().registerFactories(manager -> new CustomGuiModule().register(manager));
    }

    @Override
    public void postInitialize() {}

    @Override
    public String getPluginId() {
        return MOD_ID;
    }

    @Override
    public ModVersion getMinimumVersion() {
        return ModVersion.parse("1.2.2.5");
    }

    @Override
    public ModContainer getContainer() {
        return FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .orElseThrow(() -> new IllegalStateException("Slime Custom ClickGui plugin mod container not found."));
    }
}
