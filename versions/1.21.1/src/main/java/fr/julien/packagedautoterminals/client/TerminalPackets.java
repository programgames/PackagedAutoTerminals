package fr.julien.packagedautoterminals.client;

import fr.julien.packagedautoterminals.menu.PatTerminalMenu;
import fr.julien.packagedautoterminals.network.TerminalFrame;
import net.minecraft.client.Minecraft;

public final class TerminalPackets {
    private TerminalPackets() {}

    public static void receive(TerminalFrame frame) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof PatTerminalMenu menu && menu.containerId == frame.menuId()) {
            menu.receiveFrame(frame);
        }
    }
}
