package fr.julien.packagedautoterminals.network;

import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.client.TerminalPackets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PatNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "terminal"), () -> VERSION,
            VERSION::equals, VERSION::equals);

    private PatNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(TerminalFrame.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TerminalFrame::encode).decoder(TerminalFrame::decode)
                .consumerMainThread((frame, context) -> TerminalPackets.receive(frame)).add();
    }

    public static void send(ServerPlayer player, int menuId, TerminalSync.Update update) {
        TerminalFrame.send(menuId, update, frame -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), frame));
    }
}
