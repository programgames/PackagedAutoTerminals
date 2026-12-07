package fr.julien.packagedautoterminals.client;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.init.client.InitScreens;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.menu.PatTerminalMenu;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PatTerminalScreen extends AEBaseScreen<PatTerminalMenu> {
    public PatTerminalScreen(PatTerminalMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> InitScreens.register(PatMenus.TERMINAL.get(), PatTerminalScreen::new,
                "/screens/packagedautoterminals/terminal.json"));
    }
}
