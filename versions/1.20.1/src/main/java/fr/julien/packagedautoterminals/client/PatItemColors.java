package fr.julien.packagedautoterminals.client;

import appeng.api.util.AEColor;
import appeng.client.render.StaticItemColor;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.registry.PatItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PatItemColors {
    private PatItemColors() {}

    @SubscribeEvent
    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(new StaticItemColor(AEColor.TRANSPARENT), PatItems.TERMINAL.get());
    }
}
