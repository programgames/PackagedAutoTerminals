package fr.julien.packagedautoterminals.common;

import appeng.api.networking.IGrid;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public record TerminalContext(Host hostObject) {
    public interface Host extends appeng.api.networking.security.IActionHost {}

    public IGrid grid() {
        var node = hostObject.getActionableNode();
        return node != null && node.isActive() ? node.getGrid() : null;
    }

    public boolean canUse(Player player) {
        if (hostObject instanceof fr.julien.packagedautoterminals.item.WirelessPatTerminalItem.Host wireless) {
            return wireless.available(player);
        }
        if (!(hostObject instanceof PatTerminalPart part)) return false;
        var host = part.getHost();
        if (host == null || !host.isInWorld() || host.getPart(part.getSide()) != part) return false;
        var block = part.getBlockEntity();
        return block.getLevel() == player.level()
                && player.distanceToSqr(Vec3.atCenterOf(block.getBlockPos())) <= 64
                && grid() != null;
    }
}
