package fr.julien.packagedautoterminals.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class PatConfig {
    private static final ForgeConfigSpec.Builder SERVER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder CLIENT = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.IntValue REFRESH_TICKS = SERVER.defineInRange("refreshTicks", 20, 5, 200);
    public static final ForgeConfigSpec.BooleanValue PULL_HOLDER = SERVER.define("pullHolderFromNetwork", true);
    public static final ForgeConfigSpec.BooleanValue PORTABLE_ENCODER = SERVER.define("portableEncoder", true);
    public static final ForgeConfigSpec.BooleanValue MACHINES_TAB = SERVER.define("machinesTab", true);
    public static final ForgeConfigSpec.IntValue HIGHLIGHT_SECONDS = CLIENT.defineInRange("highlightSeconds", 15, 3, 120);

    private PatConfig() {}

    public static void register(ModLoadingContext context) {
        context.registerConfig(ModConfig.Type.SERVER, SERVER.build());
        context.registerConfig(ModConfig.Type.CLIENT, CLIENT.build());
    }
}
