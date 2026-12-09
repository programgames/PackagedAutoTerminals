package fr.julien.packagedautoterminals.network;

import fr.julien.packagedautoterminals.client.TerminalPackets;
import fr.julien.packagedautoterminals.menu.PatEditorMenu;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import thelm.packagedauto.api.PackagedAutoApi;

public final class PatNetwork {
    private PatNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(EditorFill.TYPE, EditorFill.CODEC, (fill, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof PatEditorMenu menu
                    && menu.containerId == fill.menuId() && menu.stillValid(player)) {
                var type = PackagedAutoApi.instance().getRecipeTypeRegistry().get(fill.recipeType());
                menu.editor.fill(type, fill.stacks());
            }
        });
        registrar.playToClient(TerminalFrame.TYPE, TerminalFrame.CODEC,
                (frame, context) -> TerminalPackets.receive(frame));
    }

    public static void fill(EditorFill fill) {
        PacketDistributor.sendToServer(fill);
    }

    public static void send(ServerPlayer player, int menuId, TerminalSync.Update update) {
        TerminalFrame.send(menuId, update, frame -> PacketDistributor.sendToPlayer(player, frame));
    }
}
