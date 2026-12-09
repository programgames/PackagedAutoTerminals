package fr.julien.packagedautoterminals.client;

import appeng.api.util.AEColor;
import appeng.client.render.StaticItemColor;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.registry.PatItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PatItemColors {
    private PatItemColors() {}

    @SubscribeEvent
    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(new StaticItemColor(AEColor.TRANSPARENT), PatItems.TERMINAL.get());
    }
}
