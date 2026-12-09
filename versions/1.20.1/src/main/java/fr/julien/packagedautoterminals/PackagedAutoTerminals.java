package fr.julien.packagedautoterminals;

import appeng.api.parts.PartModels;
import appeng.items.parts.PartModelsHelper;
import fr.julien.packagedautoterminals.config.PatConfig;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import fr.julien.packagedautoterminals.registry.PatCreativeTab;
import fr.julien.packagedautoterminals.registry.PatItems;
import fr.julien.packagedautoterminals.registry.PatMenus;
import fr.julien.packagedautoterminals.network.PatNetwork;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Reference.MOD_ID)
public final class PackagedAutoTerminals {
    public PackagedAutoTerminals(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        PatConfig.register(context);
        PartModels.registerModels(PartModelsHelper.createModels(PatTerminalPart.class));
        PatItems.ITEMS.register(bus);
        PatCreativeTab.TABS.register(bus);
        PatMenus.MENUS.register(bus);
        PatNetwork.register();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            PatMenus.registerOpener();
            PatItems.WIRELESS_TERMINAL.get().register();
        }));
    }
}
