package fr.julien.packagedautoterminals.common;

import java.util.Collections;
import java.util.List;
import appeng.api.inventories.InternalInventory;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.block.entity.EncoderBlockEntity;
import thelm.packagedauto.recipe.ProcessingPackageRecipeType;

/** The first 90 slots match the Encoder indices; the last nine show packages. */
public final class EditorInventory implements InternalInventory {
    public static final int INPUTS = 81, PREVIEW = 90, SIZE = 99, MAX_COUNT = 4096;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final Level level;
    private IPackageRecipeType type = ProcessingPackageRecipeType.INSTANCE;
    private IPackageRecipeInfo recipe;
    private long revision;

    public EditorInventory(Level level) {
        this.level = level;
    }

    public IPackageRecipeType type() { return type; }
    public IPackageRecipeInfo recipe() { return recipe; }
    public long revision() { return revision; }

    public static boolean allowed(IPackageRecipeType type) {
        return type != null && (type == ProcessingPackageRecipeType.INSTANCE
                || !EncoderBlockEntity.disabledRecipeTypes.contains(type.getName().toString()));
    }

    public boolean editable(int index) {
        return editable(type,index);
    }

    public static boolean editable(IPackageRecipeType type,int index) {
        return type!=null && index >= 0 && index < PREVIEW && (index < INPUTS || type.canSetOutput())
                && type.getEnabledSlots().contains(index);
    }

    @Override public int size() { return SIZE; }
    @Override public ItemStack getStackInSlot(int slot) { return stacks.get(slot); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return editable(slot); }

    @Override
    public void setItemDirect(int slot, ItemStack stack) {
        if (level.isClientSide) {
            stacks.set(slot, stack.copy());
            return;
        }
        if (!editable(slot) || !allowed(type) || stack.getCount() > MAX_COUNT) return;
        stacks.set(slot, stack.copy());
        rebuild();
    }

    public static boolean accepts(IPackageRecipeType type, java.util.Map<Integer,ItemStack> contents) {
        if (!allowed(type) || contents.isEmpty() || contents.size()>PREVIEW) return false;
        for (var entry:contents.entrySet()) {
            if (!editable(type,entry.getKey()) || entry.getValue()==null || entry.getValue().getCount()>MAX_COUNT) return false;
        }
        return true;
    }

    public void fill(IPackageRecipeType next,java.util.Map<Integer,ItemStack> contents) {
        if (!accepts(next,contents)) return;
        type=next;
        Collections.fill(stacks,ItemStack.EMPTY);
        contents.forEach((slot,stack) -> stacks.set(slot,stack.copy()));
        rebuild();
    }

    public void selectType(IPackageRecipeType next) {
        if (!allowed(next)) return;
        type = next;
        for (int i = 0; i < SIZE; i++) if (!editable(i)) stacks.set(i, ItemStack.EMPTY);
        rebuild();
    }

    public void load(IPackageRecipeInfo existing) {
        Collections.fill(stacks, ItemStack.EMPTY);
        if (existing != null) {
            type = existing.getRecipeType();
            existing.getEncoderStacks().forEach((index, stack) -> {
                if (editable(index)) stacks.set(index, stack.copy());
            });
        }
        rebuild();
    }

    public static int amount(ItemStack stack) {
        if (stack.getItem() instanceof thelm.packagedauto.api.IVolumePackageItem item) {
            var volume = item.getVolumeStack(stack);
            if (volume != null) return volume.getAmount();
        }
        return stack.getCount();
    }

    private static ItemStack withAmount(ItemStack stack, int count) {
        if (stack.getItem() instanceof thelm.packagedauto.api.IVolumePackageItem item) {
            var volume = item.getVolumeStack(stack).copy();
            volume.setAmount(count);
            return thelm.packagedauto.api.PackagedAutoApi.instance().miscHelper().makeVolumePackage(volume);
        }
        return stack.copyWithCount(count);
    }

    public String changeAmount(int slot, int count, boolean ratio) {
        if (!editable(slot) || stacks.get(slot).isEmpty() || count < 0) return "invalid";
        if (count==0) { setItemDirect(slot,ItemStack.EMPTY); return null; }
        if (!type.canSetOutput()) return "amount_locked";
        int before = amount(stacks.get(slot));
        if (before <= 0) return "invalid";
        var changes = new java.util.HashMap<Integer, ItemStack>();
        for (int i = 0; i < PREVIEW; i++) {
            var stack = stacks.get(i);
            if (stack.isEmpty() || !editable(i) || (i != slot && !ratio)) continue;
            long total = (long)amount(stack) * count;
            if (total % before != 0) return "ratio_not_exact";
            long value = total / before;
            int max = stack.getItem() instanceof thelm.packagedauto.api.IVolumePackageItem ? 1000000000 : MAX_COUNT;
            if (value > max) return "ratio_too_large";
            changes.put(i, withAmount(stack,(int)value));
        }
        changes.forEach(stacks::set);
        rebuild();
        return null;
    }

    private List<ItemStack> copies(int from, int to) {
        return stacks.subList(from, to).stream().map(ItemStack::copy).toList();
    }

    private void rebuild() {
        revision++;
        recipe = null;
        Collections.fill(stacks.subList(type.canSetOutput() ? PREVIEW : INPUTS, SIZE), ItemStack.EMPTY);
        var candidate = type.getNewRecipeInfo();
        candidate.generateFromStacks(copies(0, INPUTS), type.canSetOutput() ? copies(INPUTS, PREVIEW) : List.of(), level);
        if (!candidate.isPackageable()) return;
        recipe = candidate;
        if (!type.canSetOutput()) {
            var outputs = candidate.getOutputs();
            for (int i = 0; i < Math.min(9, outputs.size()); i++) stacks.set(INPUTS+i, outputs.get(i).copy());
        }
        var patterns = candidate.getPatterns();
        for (int i = 0; i < Math.min(9, patterns.size()); i++) stacks.set(PREVIEW+i, patterns.get(i).getOutput().copy());
    }
}
