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
    private static final String VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "terminal"), () -> VERSION,
            VERSION::equals, VERSION::equals);

    private PatNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(EditorFill.class,1,NetworkDirection.PLAY_TO_SERVER)
                .encoder(EditorFill::encode).decoder(EditorFill::decode)
                .consumerMainThread((fill,context) -> {
                    var player=context.get().getSender();
                    if (player!=null && player.containerMenu instanceof fr.julien.packagedautoterminals.menu.PatEditorMenu menu
                            && menu.containerId==fill.menuId() && menu.stillValid(player)) {
                        var type=thelm.packagedauto.api.PackagedAutoApi.instance().getRecipeTypeRegistry().get(fill.type());
                        menu.editor.fill(type,fill.stacks());
                    }
                }).add();
        CHANNEL.messageBuilder(TerminalFrame.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TerminalFrame::encode).decoder(TerminalFrame::decode)
                .consumerMainThread((frame, context) -> TerminalPackets.receive(frame)).add();
    }

    public static void fill(EditorFill fill) { CHANNEL.sendToServer(fill); }

    public static void send(ServerPlayer player, int menuId, TerminalSync.Update update) {
        TerminalFrame.send(menuId, update, frame -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), frame));
    }
}
