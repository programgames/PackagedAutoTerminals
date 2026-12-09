package fr.julien.packagedautoterminals.common;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.item.PackagedAutoItems;

public final class NetworkItems {
    private NetworkItems() {}

    public static boolean hasBlankHolder(IGrid grid, IActionSource source) {
        return !extractBlankHolder(grid, source, Actionable.SIMULATE).isEmpty();
    }

    public static ItemStack extractBlankHolder(IGrid grid, IActionSource source, Actionable mode) {
        if (grid == null) return ItemStack.EMPTY;
        var key = AEItemKey.of(PackagedAutoItems.RECIPE_HOLDER.get());
        long amount = StorageHelper.poweredExtraction(grid.getEnergyService(),
                grid.getStorageService().getInventory(), key, 1, source, mode);
        return amount == 1 ? key.toStack() : ItemStack.EMPTY;
    }

    public static ItemStack insert(IGrid grid, ItemStack stack, IActionSource source) {
        if (grid == null || stack.isEmpty()) return stack;
        long stored = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(),
                AEItemKey.of(stack), stack.getCount(), source);
        return stack.copyWithCount(stack.getCount() - (int) stored);
    }
}
