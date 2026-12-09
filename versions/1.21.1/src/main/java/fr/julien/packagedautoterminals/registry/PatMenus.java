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
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class PatMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Reference.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<PatTerminalMenu>> TERMINAL = MENUS.register("terminal",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> {
                var locator = MenuLocators.readFromPacket(buffer);
                var part = locator.locate(inventory.player, TerminalContext.Host.class);
                var menu = new PatTerminalMenu(id, inventory, part);
                menu.setLocator(locator);
                menu.setReturnedFromSubScreen(buffer.readBoolean());
                return menu;
            }));

    public static final DeferredHolder<MenuType<?>, MenuType<PatEditorMenu>> EDITOR = MENUS.register("editor",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> {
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
        player.openMenu(new SimpleMenuProvider((id,inv,user) ->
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
            serverPlayer.openMenu( provider, buffer -> {
                MenuLocators.writeToPacket(buffer, locator);
                buffer.writeBoolean(returning);
            });
            return true;
        });
    }
}
