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
import thelm.packagedauto.item.PackagedAutoItems;

public final class PatEditorMenu extends AEBaseMenu {
    private final TerminalContext terminal;
    private final String dimension;
    private final BlockPos anchor;
    public final EditorInventory editor;
    public final net.minecraft.world.SimpleContainer holders = new net.minecraft.world.SimpleContainer(2);
    public final boolean holderMode;
    private List<ItemStack> seen = List.of(ItemStack.EMPTY,ItemStack.EMPTY);
    @GuiSync(8) public String groupName = "";
    @GuiSync(9) public boolean drift;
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

    public PatEditorMenu(int id, Inventory inventory, TerminalContext.Host part, String dimension, BlockPos anchor) {
        super(PatMenus.EDITOR.get(), id, inventory, part);
        terminal = new TerminalContext(part);
        holderMode = dimension.isEmpty();
        this.dimension = dimension;
        this.anchor = anchor;
        editor = new EditorInventory(inventory.player.level());
        for (int i = 0; i < EditorInventory.SIZE; i++) {
            final int index = i;
            // Keep the vanilla slot packet count at one. The data slot carries the displayed amount.
            addSlot(new FakeSlot(editor, i) {
                @Override public boolean canSetFilterTo(ItemStack stack) { return false; }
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
        if (holderMode) {
            for (int i=0;i<2;i++) {
                addSlot(new net.minecraft.world.inventory.Slot(holders,i,9+i*71,3) {
                    @Override public boolean mayPlace(ItemStack stack) { return stack.is(thelm.packagedauto.item.PackagedAutoItems.RECIPE_HOLDER.get()); }
                    @Override public int getMaxStackSize() { return 1; }
                });
            }
        }
        createPlayerInventorySlots(inventory);
        registerClientAction("rename",String.class,this::rename);
        registerClientAction("scale",Integer.class,this::scale);
        registerClientAction("sync",this::syncHolders);
        registerClientAction("tab", Integer.class, this::selectTab);
        registerClientAction("cycle", Boolean.class, this::cycle);
        registerClientAction("amount", Amount.class, this::amount);
        registerClientAction("save", () -> write(false));
        registerClientAction("delete", () -> write(true));
        registerClientAction("clear", () -> editor.load(null));
        registerClientAction("back", () -> {
            if (getLocator()!=null) MenuOpener.returnTo(PatMenus.TERMINAL.get(),getPlayer(),getLocator());
            else getPlayer().closeContainer();
        });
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
        groupName=group.customName()==null ? "" : group.customName();
        loadTabs(group.recipes,recipe);
    }

    private void loadTabs(List<IPackageRecipeInfo> recipes, IPackageRecipeInfo recipe) {
        tabs = List.copyOf(recipes);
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
        if (holderMode) {
            loadTabs(holderRecipes(),recipe);
            return;
        }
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

    public void requestRename(String name) { sendClientAction("rename",name); }
    public void requestScale(int factor) { sendClientAction("scale",factor); }

    private List<IPackageRecipeInfo> holderRecipes() {
        var recipes = new ArrayList<IPackageRecipeInfo>();
        for (int i=0;i<2;i++) RecipeWriter.addMissing(recipes,RecipeWriter.recipesOf(holders.getItem(i)));
        return recipes;
    }

    private void rememberHolders() {
        seen=List.of(holders.getItem(0).copy(),holders.getItem(1).copy());
        drift=!seen.get(0).isEmpty() && !seen.get(1).isEmpty()
                && !RecipeWriter.recipesOf(seen.get(0)).equals(RecipeWriter.recipesOf(seen.get(1)));
    }

    private void syncHolders() {
        if (!holderMode || !stillValid(getPlayer())) return;
        var union=holderRecipes();
        if (union.size()>RecipeWriter.maxRecipes()) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
        if (holders.getItem(0).isEmpty() || holders.getItem(1).isEmpty()) { tell(true,"insert_holder"); return; }
        for (int i=0;i<2;i++) {
            var copy=holders.getItem(i).copy();
            RecipeWriter.setRecipes(copy,union);
            holders.setItem(i,copy);
        }
        rememberHolders();
        loadTabs(union,original);
        tell(false,"holders_synced",union.size());
    }

    private void writeHolders(boolean delete) {
        if (!stillValid(getPlayer())) return;
        if (holders.isEmpty()) { tell(true,"insert_holder"); return; }
        if (original!=null && !holderRecipes().contains(original)) { tell(true,"group_changed"); return; }
        if (delete && original==null) { tell(true,"nothing_to_delete"); return; }
        var replacement=delete ? null : editor.recipe();
        if (!delete && (replacement==null || !EditorInventory.allowed(editor.type()))) { tell(true,"invalid"); return; }
        var copies=List.of(holders.getItem(0).copy(),holders.getItem(1).copy());
        int changed=0;
        for (var copy:copies) {
            var result=RecipeWriter.editHolder(copy,original,replacement);
            if (result==RecipeWriter.Outcome.FULL) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
            if (result==RecipeWriter.Outcome.CHANGED) changed++;
        }
        for (int i=0;i<2;i++) holders.setItem(i,copies.get(i));
        rememberHolders();
        loadTabs(holderRecipes(),replacement);
        tell(false,"holders_written",changed);
    }

    private List<BaseBlockEntity> editableMachines(ProviderPairing.Group group) {
        if (group==null || !members.equals(group.machines.stream().map(m -> m.dimension+"/"+m.pos.asLong()).sorted().toList())) {
            tell(true,"group_changed");
            return List.of();
        }
        var machines=new ArrayList<BaseBlockEntity>();
        for (var member:group.machines) {
            var machine=ProviderScanner.find(terminal.grid(),member.dimension,member.pos);
            if (machine==null) { tell(true,"machine_gone"); return List.of(); }
            if (!machine.getLevel().mayInteract(getPlayer(),member.pos)) {
                deny(machine);
                return List.of();
            }
            machines.add(machine);
        }
        return machines;
    }

    private void deny(BaseBlockEntity machine) {
        refused=true;
        message=Component.translatable("gui.packagedautoterminals.no_permission").append(" ")
                .append(machine.getBlockState().getBlock().getName()).append(" "+machine.getBlockPos().toShortString());
    }

    private void rename(String value) {
        if (holderMode || !stillValid(getPlayer())) return;
        var group=currentGroup();
        var machines=editableMachines(group);
        if (machines.isEmpty()) return;
        for (var member:group.machines) GroupNames.get(((ServerPlayer)getPlayer()).serverLevel()).set(member.dimension,member.pos,value);
        var renamed=currentGroup();
        if (renamed!=null) {
            members=renamed.machines.stream().map(m -> m.dimension+"/"+m.pos.asLong()).sorted().toList();
            groupName=GroupNames.sanitize(value);
        }
        tell(false,"renamed");
    }

    private void scale(Integer signedFactor) {
        if (signedFactor==null || !stillValid(getPlayer())) return;
        int factor=Math.abs(signedFactor);
        if (factor<RecipeScale.MIN_FACTOR || factor>RecipeScale.MAX_FACTOR) return;
        if (cleanRevision!=editor.revision()) { tell(true,"scale_unsaved"); return; }
        boolean divide=signedFactor<0;
        var group=holderMode ? null : currentGroup();
        var machines=holderMode ? List.<BaseBlockEntity>of() : editableMachines(group);
        if (!holderMode && machines.isEmpty()) return;
        var from=holderMode ? holderRecipes() : group.recipes;
        var to=new ArrayList<IPackageRecipeInfo>();
        int changed=0;
        for (var recipe:from) {
            if (!recipe.getRecipeType().canSetOutput()) { to.add(recipe); continue; }
            var draft=new EditorInventory(getPlayer().level());
            draft.load(recipe);
            int slot=0;
            while (slot<90 && draft.getStackInSlot(slot).isEmpty()) slot++;
            if (slot==90) { tell(true,"invalid"); return; }
            var stack=draft.getStackInSlot(slot);
            int before=EditorInventory.amount(stack);
            long count=RecipeScale.scale(before,factor,divide,Integer.MAX_VALUE);
            if (count<1) { tell(true,divide?"scale_not_exact":"scale_too_large",before); return; }
            var error=draft.changeAmount(slot,(int)count,true);
            if (error!=null || draft.recipe()==null) { tell(true,error==null?"invalid":error,EditorInventory.MAX_COUNT); return; }
            to.add(draft.recipe());
            changed++;
        }
        if (changed==0) { tell(true,"scale_nothing"); return; }
        var duplicate=RecipeScale.firstDuplicate(to);
        if (duplicate!=null) { tell(true,"scale_collision",duplicate[0]+1,duplicate[1]+1); return; }
        int originalIndex = original == null ? -1 : from.indexOf(original);
        var next = originalIndex < 0 ? null : to.get(originalIndex);
        if (holderMode) {
            for (int i=0;i<2;i++) {
                var copy=holders.getItem(i).copy();
                if (RecipeWriter.mapHolder(copy,from,to)) holders.setItem(i,copy);
            }
            rememberHolders();
            loadTabs(holderRecipes(),next);
        } else {
            for (var machine:machines) {
                int slot=ProviderRole.of(machine.getClass()).holderSlot;
                var copy=machine.getItemHandler().getStackInSlot(slot).copy();
                if (RecipeWriter.mapHolder(copy,from,to)) machine.getItemHandler().setStackInSlot(slot,copy);
            }
            var refreshed=currentGroup();
            if (refreshed!=null) open(refreshed,next);
        }
        if (changed!=from.size()) tell(false,"recipes_scaled_skipped",changed,from.size()-changed);
        else tell(false,changed==1?"recipes_scaled_one":"recipes_scaled",changed);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (holderMode && !player.level().isClientSide) clearContainer(player,holders);
    }

    private record Write(BaseBlockEntity machine,int slot,ItemStack holder,boolean needsBlank) {}

    private void write(boolean delete) {
        if (!(getPlayer() instanceof ServerPlayer player) || !stillValid(player)) return;
        if (holderMode) { writeHolders(delete); return; }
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
            if (empty) holder = new ItemStack(PackagedAutoItems.RECIPE_HOLDER.get());
            var outcome = RecipeWriter.editHolder(holder,original,replacement);
            if (outcome == RecipeWriter.Outcome.FULL) { tell(true,"group_full",RecipeWriter.maxRecipes()); return; }
            if (outcome == RecipeWriter.Outcome.CHANGED) writes.add(new Write(machine,slot,holder,empty));
        }
        for (var write : writes) {
            if (!write.needsBlank()) continue;
            if (NetworkItems.extractBlankHolder(grid,source,Actionable.MODULATE).isEmpty()) {
                for (int i=0;i<borrowed;i++) {
                    var remainder=NetworkItems.insert(grid,new ItemStack(PackagedAutoItems.RECIPE_HOLDER.get()),source);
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
        return super.stillValid(player) && (player.level().isClientSide || (holderMode ? PatConfig.PORTABLE_ENCODER.get() : terminal.canUse(player)));
    }

    @Override public void broadcastChanges() {
        if (!isClientSide()) {
            if (holderMode && (!ItemStack.matches(seen.get(0),holders.getItem(0)) || !ItemStack.matches(seen.get(1),holders.getItem(1)))) {
                rememberHolders();
                var recipes=holderRecipes();
                loadTabs(recipes,recipes.isEmpty()?null:recipes.get(0));
            }
            typeId=PackagedAutoApi.instance().getId(editor.type());
            dirty=cleanRevision!=editor.revision();
            valid=editor.recipe()!=null;
        }
        super.broadcastChanges();
    }
}
