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
    private final SecondClick confirmation=new SecondClick(3000);
    @GuiSync(2) public net.minecraft.network.chat.Component feedback=net.minecraft.network.chat.Component.empty();
    @GuiSync(3) public boolean refused;

    private long revision;
    @GuiSync(1)
    public boolean machinesTab;

    public PatTerminalMenu(int id, Inventory inventory, TerminalContext.Host part) {
        super(PatMenus.TERMINAL.get(), id, inventory, part);
        terminal = new TerminalContext(part);
        createPlayerInventorySlots(inventory);
        registerClientAction("holders",() -> {
            if (getPlayer() instanceof ServerPlayer player && stillValid(player)) PatMenus.openHolders(player);
        });
        registerClientAction("row",RowAction.class,this::act);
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
            ListTag recipes = PackagedAutoApi.instance().miscHelper().saveRecipeList(new ListTag(), row.recipes, getPlayer().registryAccess());
            providers.add(new TerminalSync.Provider("p/" + row.dimension + "/" + row.pos.asLong(), data, recipes));
        }
        Map<String, CompoundTag> machines = new HashMap<>();
        if (machinesTab) {
            for (var row : MachineSnapshot.scan(grid)) {
                CompoundTag data = location(row.dimension(), row.pos(), row.name(), row.active());
                data.put("icon", row.icon().saveOptional(getPlayer().registryAccess()));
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

    public enum Operation { REPAIR, RETURN, DELETE }
    public record RowAction(Selection target, Operation operation) {}

    public void openHolders() { sendClientAction("holders"); }

    public void rowAction(ProviderSnapshot anchor,int index,Operation operation) {
        String key="p/"+anchor.dimension+"/"+anchor.pos.asLong();
        var row=rows.get(key);
        if (row!=null) sendClientAction("row",new RowAction(new Selection(key,row.getString("list"),index),operation));
    }

    private void tell(boolean error,String key,Object... values) {
        refused=error;
        feedback=net.minecraft.network.chat.Component.translatable("gui.packagedautoterminals."+key,values);
    }

    private void act(RowAction action) {
        if (action==null || action.target()==null || action.operation()==null || !(getPlayer() instanceof ServerPlayer player) || !stillValid(player)) return;
        var target=action.target();
        var row=rows.get(target.provider());
        if (row==null || !row.getString("list").equals(target.list()) || !rows.containsKey(target.list())) return;
        var grid=terminal.grid();
        var group=ProviderPairing.groupOf(ProviderPairing.group(ProviderScanner.scan(grid)),row.getString("dimension"),BlockPos.of(row.getLong("pos")));
        if (group==null) { tell(true,"machine_gone"); return; }
        var recipeList=PackagedAutoApi.instance().miscHelper().loadRecipeList(rows.get(target.list()).getList("recipes",10), getPlayer().registryAccess());
        var op=action.operation();
        var recipe=target.recipe()>=0 && target.recipe()<recipeList.size()?recipeList.get(target.recipe()):null;
        if (op==Operation.DELETE && (recipe==null || !group.recipes.contains(recipe))) { tell(true,"group_changed"); return; }
        if (op!=Operation.REPAIR && !confirmation.confirms(action,net.minecraft.Util.getMillis())) {
            tell(true,op==Operation.DELETE?"delete_confirm":"remove_holder_confirm");
            return;
        }
        var machines=new ArrayList<thelm.packagedauto.block.entity.BaseBlockEntity>();
        for (var member:group.machines) {
            var machine=ProviderScanner.find(grid,member.dimension,member.pos);
            if (machine==null) { tell(true,"machine_gone"); return; }
            if (!machine.getLevel().mayInteract(player,member.pos)) {
                tell(true,"no_permission");
                feedback=feedback.copy().append(" ").append(machine.getBlockState().getBlock().getName()).append(" "+member.pos.toShortString());
                return;
            }
            machines.add(machine);
        }
        int changed=0, failed=0;
        for (var machine:machines) {
            var handler=machine.getItemHandler();
            int slot=ProviderRole.of(machine.getClass()).holderSlot;
            var holder=handler.getStackInSlot(slot).copy();
            if (op==Operation.RETURN) {
                if (holder.isEmpty()) continue;
                var rest=NetworkItems.insert(grid,holder,getActionSource());
                if (rest.getCount()==holder.getCount()) { failed++; continue; }
                handler.setStackInSlot(slot,rest); changed++;
            } else if (op==Operation.DELETE) {
                if (RecipeWriter.editHolder(holder,recipe,null)==RecipeWriter.Outcome.CHANGED) {
                    handler.setStackInSlot(slot,holder); changed++;
                }
            } else {
                if (group.recipes.size()>RecipeWriter.maxRecipes()) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
                boolean blank=holder.isEmpty();
                if (blank) {
                    if (!PatConfig.PULL_HOLDER.get()) { tell(true,"insert_holder_first"); return; }
                    holder=NetworkItems.extractBlankHolder(grid,getActionSource(),appeng.api.config.Actionable.MODULATE);
                    if (holder.isEmpty()) { failed++; continue; }
                }
                var recipes=new ArrayList<>(RecipeWriter.recipesOf(holder));
                if (RecipeWriter.addMissing(recipes,group.recipes)>0 || blank) {
                    RecipeWriter.setRecipes(holder,recipes);
                    handler.setStackInSlot(slot,holder); changed++;
                }
            }
        }
        if (failed>0) tell(true,op==Operation.RETURN?"holders_partial":"applied_partial",changed,failed);
        else tell(false,changed==1?"applied_to_one":"applied_to",changed);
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
        var recipes = PackagedAutoApi.instance().miscHelper().loadRecipeList(list.getList("recipes",10), getPlayer().registryAccess());
        if (request.recipe() >= recipes.size()) return;
        var original = request.recipe() < 0 ? null : recipes.get(request.recipe());
        var dimension = row.getString("dimension");
        var pos = BlockPos.of(row.getLong("pos"));
        var group = ProviderPairing.groupOf(ProviderPairing.group(ProviderScanner.scan(terminal.grid())),dimension,pos);
        if (group == null || original != null && !group.recipes.contains(original)) return;
        if (request.recipe()<0) {
            if (group.needsHolder() && !PatConfig.PULL_HOLDER.get()) { tell(true,"insert_holder_first"); return; }
            if (group.needsHolder() && !NetworkItems.hasBlankHolder(terminal.grid(),getActionSource())) { tell(true,"no_blank_holder"); return; }
            if (group.recipes.size()>=RecipeWriter.maxRecipes()) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
        }
        var locator = getLocator();
        var provider = new net.minecraft.world.SimpleMenuProvider((id, inventory, user) -> {
            var menu = new PatEditorMenu(id, inventory, terminal.hostObject(), dimension, pos);
            menu.setLocator(locator);
            menu.open(group,original);
            return menu;
        },net.minecraft.network.chat.Component.translatable("gui.packagedautoterminals.editor"));
        player.openMenu(provider,buffer -> {
            buffer.writeBoolean(false);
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
