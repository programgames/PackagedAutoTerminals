package fr.julien.packagedautoterminals.common;

import java.util.ArrayList;
import java.util.List;
import appeng.api.networking.IGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeListItem;
import thelm.packagedauto.block.entity.BaseBlockEntity;

public final class ProviderScanner {
    private ProviderScanner() {}

    public static List<ProviderSnapshot> scan(IGrid grid) {
        List<ProviderSnapshot> providers = new ArrayList<>();
        if (grid == null) return providers;
        for (Class<?> type : grid.getMachineClasses()) {
            ProviderRole role = ProviderRole.of(type);
            if (role == ProviderRole.UNKNOWN) continue;
            for (var node : grid.getMachineNodes(type)) {
                if (node.getOwner() instanceof BaseBlockEntity machine && machine.getLevel() instanceof ServerLevel level) {
                    ProviderSnapshot row = new ProviderSnapshot();
                    row.role = role;
                    row.pos = machine.getBlockPos();
                    row.dimension = level.dimension().location().toString();
                    row.customName = GroupNames.get(level).get(row.dimension, row.pos);
                    row.icon = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(machine.getBlockState().getBlock().asItem());
                    row.name = machine.getBlockState().getBlock().getDescriptionId();
                    row.active = node.isActive();
                    ItemStack stack = machine.getItemHandler().getStackInSlot(role.holderSlot);
                    if (stack.getItem() instanceof IPackageRecipeListItem holder) {
                        row.holderPresent = true;
                        var list = holder.getRecipeList(stack);
                        if (list != null) row.recipes.addAll(list.getRecipeList());
                    }
                    providers.add(row);
                }
            }
        }
        return providers;
    }

    public static BaseBlockEntity find(IGrid grid, String dimension, BlockPos pos) {
        if (grid == null) return null;
        for (Class<?> type : grid.getMachineClasses()) {
            if (ProviderRole.of(type) == ProviderRole.UNKNOWN) continue;
            for (Object host : grid.getActiveMachines(type)) {
                if (host instanceof BaseBlockEntity machine && machine.getBlockPos().equals(pos)
                        && machine.getLevel() instanceof ServerLevel level
                        && level.dimension().location().toString().equals(dimension)) {
                    return machine;
                }
            }
        }
        return null;
    }
}
