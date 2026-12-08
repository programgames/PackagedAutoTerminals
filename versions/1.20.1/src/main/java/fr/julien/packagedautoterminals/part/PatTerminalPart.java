package fr.julien.packagedautoterminals.part;

import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.items.parts.PartModels;
import appeng.parts.PartModel;
import appeng.parts.reporting.AbstractDisplayPart;
import fr.julien.packagedautoterminals.Reference;
import net.minecraft.resources.ResourceLocation;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PatTerminalPart extends AbstractDisplayPart implements fr.julien.packagedautoterminals.common.TerminalContext.Host {
    @PartModels
    private static final ResourceLocation SCREEN_OFF = new ResourceLocation(Reference.MOD_ID, "part/pat_terminal_off");
    @PartModels
    private static final ResourceLocation SCREEN_ON = new ResourceLocation(Reference.MOD_ID, "part/pat_terminal_on");

    private static final IPartModel OFF = new PartModel(MODEL_BASE, SCREEN_OFF, MODEL_STATUS_OFF);
    private static final IPartModel POWERED = new PartModel(MODEL_BASE, SCREEN_ON, MODEL_STATUS_ON);
    private static final IPartModel ACTIVE = new PartModel(MODEL_BASE, SCREEN_ON, MODEL_STATUS_HAS_CHANNEL);

    public PatTerminalPart(IPartItem<?> item) {
        super(item, true);
    }

    @Override
    public boolean onPartActivate(Player player, InteractionHand hand, Vec3 hit) {
        if (super.onPartActivate(player, hand, hit)) return true;
        if (!player.level().isClientSide && !MenuOpener.open(PatMenus.TERMINAL.get(), player, MenuLocators.forPart(this))) {
            player.displayClientMessage(Component.translatable("gui.packagedautoterminals.no_power"), true);
        }
        return true;
    }

    @Override
    public IPartModel getStaticModels() {
        return selectModel(OFF, POWERED, ACTIVE);
    }
}
