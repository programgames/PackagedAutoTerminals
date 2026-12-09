package fr.julien.packagedautoterminals.common;

import java.util.ArrayList;
import java.util.List;
import appeng.api.networking.IGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import thelm.packagedauto.api.IPackageCraftingMachine;

public record MachineSnapshot(String name, ItemStack icon, String dimension, BlockPos pos,
                              String machineClass, boolean active, boolean busy) {
    public static List<MachineSnapshot> scan(IGrid grid) {
        List<MachineSnapshot> machines = new ArrayList<>();
        if (grid == null) return machines;
        for (Class<?> type : grid.getMachineClasses()) {
            if (!IPackageCraftingMachine.class.isAssignableFrom(type)) continue;
            for (var node : grid.getMachineNodes(type)) {
                Object host = node.getOwner();
                if (host instanceof BlockEntity block && host instanceof IPackageCraftingMachine crafter
                        && block.getLevel() != null) {
                    ItemStack icon = new ItemStack(block.getBlockState().getBlock());
                    machines.add(new MachineSnapshot(block.getBlockState().getBlock().getDescriptionId(), icon,
                            block.getLevel().dimension().location().toString(), block.getBlockPos(),
                            CrafterTypes.machineClass(type), node.isActive(), crafter.isBusy()));
                }
            }
        }
        return machines;
    }
}
