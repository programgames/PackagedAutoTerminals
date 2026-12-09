package fr.julien.packagedautoterminals.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;

public final class PatConfig {
    private static final ModConfigSpec.Builder SERVER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();
    public static final ModConfigSpec.IntValue REFRESH_TICKS = SERVER.defineInRange("refreshTicks", 20, 5, 200);
    public static final ModConfigSpec.BooleanValue PULL_HOLDER = SERVER.define("pullHolderFromNetwork", true);
    public static final ModConfigSpec.BooleanValue PORTABLE_ENCODER = SERVER.define("portableEncoder", true);
    public static final ModConfigSpec.BooleanValue MACHINES_TAB = SERVER.define("machinesTab", true);
    public static final ModConfigSpec.IntValue HIGHLIGHT_SECONDS = CLIENT.defineInRange("highlightSeconds", 15, 3, 120);

    private PatConfig() {}

    public static void register(ModContainer context) {
        context.registerConfig(ModConfig.Type.SERVER, SERVER.build());
        context.registerConfig(ModConfig.Type.CLIENT, CLIENT.build());
    }
}
