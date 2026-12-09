package fr.julien.packagedautoterminals;

import appeng.api.parts.PartModels;
import appeng.items.parts.PartModelsHelper;
import fr.julien.packagedautoterminals.config.PatConfig;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import fr.julien.packagedautoterminals.registry.PatCreativeTab;
import fr.julien.packagedautoterminals.registry.PatItems;
import fr.julien.packagedautoterminals.registry.PatMenus;
import fr.julien.packagedautoterminals.network.PatNetwork;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Reference.MOD_ID)
public final class PackagedAutoTerminals {
    public PackagedAutoTerminals(IEventBus bus, ModContainer context) {
        PatConfig.register(context);
        PartModels.registerModels(PartModelsHelper.createModels(PatTerminalPart.class));
        PatItems.ITEMS.register(bus);
        PatCreativeTab.TABS.register(bus);
        PatMenus.MENUS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent event) -> PatNetwork.register(event));
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            PatMenus.registerOpener();
            PatItems.WIRELESS_TERMINAL.get().register();
        }));
    }
}
