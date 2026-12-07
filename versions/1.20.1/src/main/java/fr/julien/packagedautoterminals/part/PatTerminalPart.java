package fr.julien.packagedautoterminals.part;

import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.items.parts.PartModels;
import appeng.parts.PartModel;
import appeng.parts.reporting.AbstractDisplayPart;
import fr.julien.packagedautoterminals.Reference;
import net.minecraft.resources.ResourceLocation;

public final class PatTerminalPart extends AbstractDisplayPart {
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
    public IPartModel getStaticModels() {
        return selectModel(OFF, POWERED, ACTIVE);
    }
}
