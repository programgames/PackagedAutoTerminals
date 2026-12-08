package fr.julien.packagedautoterminals.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import fr.julien.packagedautoterminals.common.*;
import fr.julien.packagedautoterminals.config.PatConfig;
import fr.julien.packagedautoterminals.network.PatNetwork;
import fr.julien.packagedautoterminals.network.TerminalSync;
import fr.julien.packagedautoterminals.network.TerminalFrame;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import thelm.packagedauto.api.PackagedAutoApi;

public final class PatTerminalMenu extends AEBaseMenu {
    private final TerminalContext terminal;
    private final TerminalSync sync = new TerminalSync();
    private final TerminalFrame.Receiver receiver = new TerminalFrame.Receiver();
    private final Map<String, CompoundTag> rows = new HashMap<>();
    private int ticks;
    private long revision;
    @GuiSync(1)
    public boolean machinesTab;

    public PatTerminalMenu(int id, Inventory inventory, PatTerminalPart part) {
        super(PatMenus.TERMINAL.get(), id, inventory, part);
        terminal = new TerminalContext(part);
        createPlayerInventorySlots(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && (player.level().isClientSide || terminal.canUse(player));
    }

    @Override
    public void broadcastChanges() {
        if (getPlayer() instanceof ServerPlayer player && player.containerMenu == this && stillValid(player)) {
            machinesTab = PatConfig.MACHINES_TAB.get();
            if (ticks++ % PatConfig.REFRESH_TICKS.get() == 0) refresh(player);
        }
        super.broadcastChanges();
    }

    private void refresh(ServerPlayer player) {
        var providers = new ArrayList<TerminalSync.Provider>();
        var grid = terminal.grid();
        for (var row : ProviderScanner.scan(grid)) {
            CompoundTag data = location(row.dimension, row.pos, row.name, row.active);
            data.putString("icon", row.icon.toString());
            data.putString("role", row.role.name());
            data.putString("customName", row.customName);
            data.putBoolean("holder", row.holderPresent);
            ListTag recipes = PackagedAutoApi.instance().miscHelper().saveRecipeList(new ListTag(), row.recipes);
            providers.add(new TerminalSync.Provider("p/" + row.dimension + "/" + row.pos.asLong(), data, recipes));
        }
        Map<String, CompoundTag> machines = new HashMap<>();
        if (machinesTab) {
            for (var row : MachineSnapshot.scan(grid)) {
                CompoundTag data = location(row.dimension(), row.pos(), row.name(), row.active());
                data.put("icon", row.icon().save(new CompoundTag()));
                data.putBoolean("busy", row.busy());
                data.putString("class", row.machineClass());
                machines.put("m/" + row.dimension() + "/" + row.pos().asLong(), data);
            }
        }
        sync.publish(providers, machines, update -> PatNetwork.send(player, containerId, update));
    }

    private static CompoundTag location(String dimension, BlockPos pos, String name, boolean active) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension);
        tag.putLong("pos", pos.asLong());
        tag.putString("name", name);
        tag.putBoolean("active", active);
        return tag;
    }

    public void receiveFrame(TerminalFrame frame) {
        receiver.receive(frame, this::receive);
    }

    private void receive(TerminalSync.Update update) {
        revision++;
        if (update.clearsMenu()) rows.clear();
        else if (update.value() == null) rows.remove(update.key());
        else rows.put(update.key(), update.value());
    }

    public long revision() {
        return revision;
    }

    public Map<String, CompoundTag> rows() {
        return java.util.Collections.unmodifiableMap(rows);
    }
}
