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
        registerClientAction("editor", Selection.class, this::openEditor);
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
        sync.publish(providers, machines, update -> {
            receive(update);
            PatNetwork.send(player, containerId, update);
        });
    }

    public record Selection(String provider, String list, int recipe) {}

    public void edit(ProviderSnapshot anchor, int index) {
        String key = "p/" + anchor.dimension + "/" + anchor.pos.asLong();
        var row = rows.get(key);
        if (row != null) sendClientAction("editor", new Selection(key, row.getString("list"), index));
    }

    private void openEditor(Selection request) {
        if (!(getPlayer() instanceof ServerPlayer player) || !stillValid(player) || request == null
                || request.provider() == null || !request.provider().startsWith("p/")) return;
        var row = rows.get(request.provider());
        if (row == null || !row.getString("list").equals(request.list()) || request.recipe() < -1) return;
        var list = rows.get(request.list());
        if (list == null) return;
        var recipes = PackagedAutoApi.instance().miscHelper().loadRecipeList(list.getList("recipes",10));
        if (request.recipe() >= recipes.size()) return;
        var original = request.recipe() < 0 ? null : recipes.get(request.recipe());
        var dimension = row.getString("dimension");
        var pos = BlockPos.of(row.getLong("pos"));
        var group = ProviderPairing.groupOf(ProviderPairing.group(ProviderScanner.scan(terminal.grid())),dimension,pos);
        if (group == null || original != null && !group.recipes.contains(original)) return;
        var locator = getLocator();
        var provider = new net.minecraft.world.SimpleMenuProvider((id, inventory, user) -> {
            var menu = new PatEditorMenu(id, inventory, terminal.part(), dimension, pos);
            menu.setLocator(locator);
            menu.open(group,original);
            return menu;
        },net.minecraft.network.chat.Component.translatable("gui.packagedautoterminals.editor"));
        net.minecraftforge.network.NetworkHooks.openScreen(player,provider,buffer -> {
            appeng.menu.locator.MenuLocators.writeToPacket(buffer,locator);
            buffer.writeUtf(dimension);
            buffer.writeBlockPos(pos);
        });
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
