package fr.julien.packagedautoterminals.registry;

import appeng.menu.MenuOpener;
import fr.julien.packagedautoterminals.menu.PatEditorMenu;
import appeng.menu.locator.MenuLocators;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.common.TerminalContext;
import fr.julien.packagedautoterminals.menu.PatTerminalMenu;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PatMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Reference.MOD_ID);
    public static final RegistryObject<MenuType<PatTerminalMenu>> TERMINAL = MENUS.register("terminal",
            () -> IForgeMenuType.create((id, inventory, buffer) -> {
                var locator = MenuLocators.readFromPacket(buffer);
                var part = locator.locate(inventory.player, TerminalContext.Host.class);
                var menu = new PatTerminalMenu(id, inventory, part);
                menu.setLocator(locator);
                menu.setReturnedFromSubScreen(buffer.readBoolean());
                return menu;
            }));

    public static final RegistryObject<MenuType<PatEditorMenu>> EDITOR = MENUS.register("editor",
            () -> IForgeMenuType.create((id, inventory, buffer) -> {
                if (buffer.readBoolean()) return new PatEditorMenu(id,inventory,null,"",net.minecraft.core.BlockPos.ZERO);
                var locator = MenuLocators.readFromPacket(buffer);
                var part = locator.locate(inventory.player, TerminalContext.Host.class);
                var menu = new PatEditorMenu(id, inventory, part, buffer.readUtf(), buffer.readBlockPos());
                menu.setLocator(locator);
                return menu;
            }));

    public static void openHolders(ServerPlayer player) {
        if (!fr.julien.packagedautoterminals.config.PatConfig.PORTABLE_ENCODER.get()) {
            player.displayClientMessage(Component.translatable("gui.packagedautoterminals.portable_disabled"),true);
            return;
        }
        NetworkHooks.openScreen(player,new SimpleMenuProvider((id,inv,user) ->
                new PatEditorMenu(id,inv,null,"",net.minecraft.core.BlockPos.ZERO),
                Component.translatable("gui.packagedautoterminals.editor")),buf -> buf.writeBoolean(true));
    }

    private PatMenus() {}

    public static void registerOpener() {
        MenuOpener.addOpener(TERMINAL.get(), (player, locator, returning) -> {
            if (!(player instanceof ServerPlayer serverPlayer)) return false;
            var part = locator.locate(player, TerminalContext.Host.class);
            if (part == null || !new TerminalContext(part).canUse(player)) return false;
            var provider = new SimpleMenuProvider((id, inventory, user) -> {
                var menu = new PatTerminalMenu(id, inventory, part);
                menu.setLocator(locator);
                return menu;
            }, Component.translatable("item.packagedautoterminals.pat_terminal"));
            NetworkHooks.openScreen(serverPlayer, provider, buffer -> {
                MenuLocators.writeToPacket(buffer, locator);
                buffer.writeBoolean(returning);
            });
            return true;
        });
    }
}
