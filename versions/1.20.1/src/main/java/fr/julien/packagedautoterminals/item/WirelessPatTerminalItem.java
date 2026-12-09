package fr.julien.packagedautoterminals.item;

import appeng.api.features.GridLinkables;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.core.AEConfig;
import appeng.helpers.WirelessTerminalMenuHost;
import appeng.hotkeys.HotkeyActions;
import appeng.hotkeys.InventoryHotkeyAction;
import appeng.items.tools.powered.WirelessTerminalItem;
import fr.julien.packagedautoterminals.common.TerminalContext;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WirelessPatTerminalItem extends WirelessTerminalItem {
    public static final String HOTKEY="packagedautoterminals.open_terminal";

    public WirelessPatTerminalItem(Properties properties) {
        super(AEConfig.instance().getWirelessTerminalBattery(),properties.stacksTo(1));
    }

    @Override public MenuType<?> getMenuType() { return PatMenus.TERMINAL.get(); }

    @Override public ItemMenuHost getMenuHost(Player player,int slot,ItemStack stack,BlockPos pos) {
        return new Host(player,slot,stack);
    }

    public final class Host extends WirelessTerminalMenuHost implements TerminalContext.Host {
        Host(Player player,int slot,ItemStack item) {
            super(player,slot,item,(user,menu) -> openFromInventory(user,slot,true));
        }
        public boolean available(Player player) {
            return ensureItemStillInSlot() && hasPower(player,0.5,getItemStack()) && rangeCheck();
        }
        @Override public String getCloseHotkey() { return HOTKEY; }
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) PatMenus.openHolders(serverPlayer);
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        var result=super.use(level,player,hand);
        if (!result.getResult().consumesAction() && hand==InteractionHand.MAIN_HAND && player.getOffhandItem().is(this)) {
            var other=super.use(level,player,InteractionHand.OFF_HAND);
            return new InteractionResultHolder<>(other.getResult(),stack);
        }
        return result;
    }

    public void register() {
        GridLinkables.register(this,LINKABLE_HANDLER);
        HotkeyActions.register(new InventoryHotkeyAction(this,(player,slot) -> {
            openFromInventory(player,slot);
            return true;
        }) {
            @Override public boolean run(Player player) {
                if (super.run(player)) return true;
                if (player.getOffhandItem().is(WirelessPatTerminalItem.this)) {
                    openFromInventory(player,net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND);
                } else player.displayClientMessage(Component.translatable("gui.packagedautoterminals.no_terminal"),true);
                return true;
            }
        }, HOTKEY);
    }
}
