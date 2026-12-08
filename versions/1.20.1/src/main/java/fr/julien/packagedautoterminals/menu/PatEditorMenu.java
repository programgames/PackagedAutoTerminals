package fr.julien.packagedautoterminals.menu;

import java.util.ArrayList;
import java.util.List;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.menu.AEBaseMenu;
import appeng.menu.MenuOpener;
import appeng.menu.guisync.GuiSync;
import appeng.menu.slot.FakeSlot;
import fr.julien.packagedautoterminals.common.*;
import fr.julien.packagedautoterminals.config.PatConfig;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.*;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedauto.item.RecipeHolderItem;

public final class PatEditorMenu extends AEBaseMenu {
    private final TerminalContext terminal;
    private final String dimension;
    private final BlockPos anchor;
    public final EditorInventory editor;
    private IPackageRecipeInfo original;
    private List<IPackageRecipeInfo> tabs = List.of();
    private List<String> members = List.of();
    public final int[] counts = new int[EditorInventory.SIZE];
    public final appeng.util.inv.AppEngInternalInventory tabIcons = new appeng.util.inv.AppEngInternalInventory(20);
    private long cleanRevision;
    private int pendingTab = -2;
    @GuiSync(1) public int typeId;
    @GuiSync(2) public int selected = -1;
    @GuiSync(3) public int recipeCount;
    @GuiSync(4) public boolean dirty;
    @GuiSync(5) public Component message = Component.empty();
    @GuiSync(6) public boolean refused;
    @GuiSync(7) public boolean valid;

    public PatEditorMenu(int id, Inventory inventory, PatTerminalPart part, String dimension, BlockPos anchor) {
        super(PatMenus.EDITOR.get(), id, inventory, part);
        terminal = new TerminalContext(part);
        this.dimension = dimension;
        this.anchor = anchor;
        editor = new EditorInventory(inventory.player.level());
        for (int i = 0; i < EditorInventory.SIZE; i++) {
            final int index = i;
            // Keep the vanilla slot packet count at one. The data slot carries the displayed amount.
            addSlot(new FakeSlot(editor, i) {
                @Override public ItemStack getItem() {
                    var value = super.getItem();
                    return value.isEmpty() ? ItemStack.EMPTY : value.copyWithCount(1);
                }
            }, i < 81 ? appeng.menu.SlotSemantics.PROCESSING_INPUTS : i < 90
                    ? appeng.menu.SlotSemantics.PROCESSING_OUTPUTS : appeng.menu.SlotSemantics.CRAFTING_RESULT);
            addDataSlot(new net.minecraft.world.inventory.DataSlot() {
                @Override public int get() { return editor.getStackInSlot(index).getCount(); }
                @Override public void set(int value) { counts[index] = value; }
            });
        }
        for (int i=0;i<tabIcons.size();i++) {
            addSlot(new FakeSlot(tabIcons,i) {
                @Override public void set(ItemStack value) {
                    if (isClientSide()) super.set(value);
                }
                @Override public boolean isActive() { return false; }
            },appeng.menu.SlotSemantics.ENCODED_PATTERN);
        }
        createPlayerInventorySlots(inventory);
        registerClientAction("tab", Integer.class, this::selectTab);
        registerClientAction("cycle", Boolean.class, this::cycle);
        registerClientAction("amount", Amount.class, this::amount);
        registerClientAction("save", () -> write(false));
        registerClientAction("delete", () -> write(true));
        registerClientAction("clear", () -> editor.load(null));
        registerClientAction("back", () -> MenuOpener.open(PatMenus.TERMINAL.get(), getPlayer(), getLocator(), true));
    }

    public record Amount(int slot, int count, boolean ratio) {}
    public void action(String name) { sendClientAction(name); }
    public void changeTab(int index) { sendClientAction("tab", index); }
    public void changeType(boolean reverse) { sendClientAction("cycle", reverse); }
    public void changeAmount(int index, int count, boolean ratio) { sendClientAction("amount", new Amount(index,count,ratio)); }

    private void amount(Amount change) {
        if (change == null) return;
        String error = editor.changeAmount(change.slot(),change.count(),change.ratio());
        if (error != null) tell(true,error,EditorInventory.MAX_COUNT);
    }

    private void cycle(boolean reverse) {
        var api = PackagedAutoApi.instance();
        var next = editor.type();
        for (int i=0; i<api.getRecipeTypeRegistry().size(); i++) {
            next = api.getNextRecipeType(next,reverse);
            if (EditorInventory.allowed(next)) {
                editor.selectType(next);
                return;
            }
        }
    }

    private ProviderPairing.Group currentGroup() {
        return ProviderPairing.groupOf(ProviderPairing.group(ProviderScanner.scan(terminal.grid())), dimension, anchor);
    }

    public void open(ProviderPairing.Group group, IPackageRecipeInfo recipe) {
        members = group.machines.stream().map(m -> m.dimension + "/" + m.pos.asLong()).sorted().toList();
        tabs = List.copyOf(group.recipes);
        original = recipe;
        selected = recipe == null ? -1 : tabs.indexOf(recipe);
        recipeCount = Math.min(tabs.size(),tabIcons.size());
        for (int i=0;i<tabIcons.size();i++) {
            var icon = i < recipeCount ? tabs.get(i).getOutputs().stream().filter(stack -> !stack.isEmpty())
                    .findFirst().orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            tabIcons.setItemDirect(i,icon.copyWithCount(1));
        }
        editor.load(recipe);
        cleanRevision = editor.revision();
        pendingTab = -2;
    }

    private void selectTab(int tab) {
        if (tab < -1 || tab >= tabs.size()) return;
        if (editor.revision()!=cleanRevision && pendingTab!=tab) {
            pendingTab=tab;
            tell(true,"unsaved");
            return;
        }
        var recipe = tab < 0 ? null : tabs.get(tab);
        var group = currentGroup();
        if (group == null || (recipe != null && !group.recipes.contains(recipe))) {
            tell(true,"group_changed");
            return;
        }
        open(group,recipe);
    }

    private void tell(boolean error,String key,Object... arguments) {
        refused=error;
        message=Component.translatable("gui.packagedautoterminals."+key,arguments);
    }

    private record Write(BaseBlockEntity machine,int slot,ItemStack holder,boolean needsBlank) {}

    private void write(boolean delete) {
        if (!(getPlayer() instanceof ServerPlayer player) || !stillValid(player)) return;
        var group = currentGroup();
        if (group == null || !members.equals(group.machines.stream().map(m -> m.dimension + "/" + m.pos.asLong()).sorted().toList())
                || original != null && !group.recipes.contains(original)) {
            tell(true,"group_changed");
            return;
        }
        if (delete && original == null) { tell(true,"nothing_to_delete"); return; }
        var replacement = delete ? null : editor.recipe();
        if (!delete && (replacement == null || !EditorInventory.allowed(editor.type()))) { tell(true,"invalid"); return; }
        var grid = terminal.grid();
        var source = IActionSource.ofPlayer(player);
        List<Write> writes = new ArrayList<>();
        int borrowed = 0;
        for (var member : group.machines) {
            var machine = ProviderScanner.find(grid,member.dimension,member.pos);
            if (machine == null) { tell(true,"machine_gone"); return; }
            if (!machine.getLevel().mayInteract(player, member.pos)) {
                refused=true;
                message=Component.translatable("gui.packagedautoterminals.no_permission").append(" ")
                        .append(machine.getBlockState().getBlock().getName()).append(" " + member.pos.toShortString());
                return;
            }
            int slot = member.role.holderSlot;
            ItemStack holder = machine.getItemHandler().getStackInSlot(slot).copy();
            boolean empty = holder.isEmpty();
            if (empty && delete) continue;
            if (empty && !PatConfig.PULL_HOLDER.get()) { tell(true,"insert_holder_first"); return; }
            if (empty) holder = new ItemStack(RecipeHolderItem.INSTANCE);
            var outcome = RecipeWriter.editHolder(holder,original,replacement);
            if (outcome == RecipeWriter.Outcome.FULL) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
            if (outcome == RecipeWriter.Outcome.CHANGED) writes.add(new Write(machine,slot,holder,empty));
        }
        for (var write : writes) {
            if (!write.needsBlank()) continue;
            if (NetworkItems.extractBlankHolder(grid,source,Actionable.MODULATE).isEmpty()) {
                for (int i=0;i<borrowed;i++) {
                    var remainder=NetworkItems.insert(grid,new ItemStack(RecipeHolderItem.INSTANCE),source);
                    if (!remainder.isEmpty()) player.getInventory().placeItemBackInInventory(remainder);
                }
                tell(true,"no_blank_holder");
                return;
            }
            borrowed++;
        }
        for (var write : writes) write.machine().getItemHandler().setStackInSlot(write.slot(),write.holder());
        var refreshed=currentGroup();
        if (refreshed!=null) open(refreshed,replacement);
        if (borrowed>0) tell(false,"applied_with_holder",writes.size(),borrowed);
        else tell(false,writes.size()==1?"applied_to_one":"applied_to",writes.size());
    }

    @Override public boolean stillValid(Player player) {
        return super.stillValid(player) && (player.level().isClientSide || terminal.canUse(player));
    }

    @Override public void broadcastChanges() {
        if (!isClientSide()) {
            typeId=PackagedAutoApi.instance().getId(editor.type());
            dirty=cleanRevision!=editor.revision();
            valid=editor.recipe()!=null;
        }
        super.broadcastChanges();
    }
}
