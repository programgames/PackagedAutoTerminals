package fr.julien.packagedautoterminals.common;

import appeng.api.networking.IGrid;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public record TerminalContext(PatTerminalPart part) {
    public IGrid grid() {
        var node = part.getActionableNode();
        return node != null && node.isActive() ? node.getGrid() : null;
    }

    public boolean canUse(Player player) {
        var host = part.getHost();
        if (host == null || !host.isInWorld() || host.getPart(part.getSide()) != part) return false;
        var block = part.getBlockEntity();
        return block.getLevel() == player.level()
                && player.distanceToSqr(Vec3.atCenterOf(block.getBlockPos())) <= 64
                && grid() != null;
    }
}
