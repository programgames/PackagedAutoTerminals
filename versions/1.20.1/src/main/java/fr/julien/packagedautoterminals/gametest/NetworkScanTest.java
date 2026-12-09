package fr.julien.packagedautoterminals.gametest;

import java.util.EnumSet;
import appeng.core.definitions.AEBlocks;
import com.mojang.logging.LogUtils;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.common.MachineSnapshot;
import fr.julien.packagedautoterminals.common.ProviderRole;
import fr.julien.packagedautoterminals.common.ProviderScanner;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import thelm.packagedauto.block.CrafterBlock;
import thelm.packagedauto.block.PackagerBlock;
import thelm.packagedauto.block.PackagingProviderBlock;
import thelm.packagedauto.block.UnpackagerBlock;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerBlockEntity;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetworkScanTest {
    @GameTest(template = "scan_network", timeoutTicks = 300)
    public static void listsConnectedMachines(GameTestHelper helper) {
        BlockPos power = new BlockPos(1, 1, 1);
        helper.setBlock(power, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(power.west(), PackagerBlock.INSTANCE);
        helper.setBlock(power.east(), UnpackagerBlock.INSTANCE);
        helper.setBlock(power.north(), PackagingProviderBlock.INSTANCE);
        helper.setBlock(power.south(), CrafterBlock.INSTANCE);
        helper.succeedWhen(() -> {
            var packager = (AEPackagerBlockEntity) helper.getBlockEntity(power.west());
            var grid = packager.getMainNode().getGrid();
            var providers = ProviderScanner.scan(grid);
            var machines = MachineSnapshot.scan(grid);
            var roles = EnumSet.noneOf(ProviderRole.class);
            providers.forEach(row -> roles.add(row.role));
            helper.assertTrue(providers.size() == 3 && roles.containsAll(EnumSet.of(
                    ProviderRole.PACKAGER, ProviderRole.UNPACKAGER, ProviderRole.COMPLETE)), "Expected three providers");
            helper.assertTrue(machines.size() == 1 && !machines.get(0).busy(), "Expected an idle crafter");
            providers.forEach(row -> LogUtils.getLogger().debug("Scan: {} at {} {}", row.role, row.dimension, row.pos));
            machines.forEach(row -> LogUtils.getLogger().debug("Scan: {} at {} {}", row.machineClass(), row.dimension(), row.pos()));
        });
    }
}
