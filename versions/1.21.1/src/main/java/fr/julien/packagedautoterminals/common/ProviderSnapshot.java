package fr.julien.packagedautoterminals.common;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import thelm.packagedauto.api.IPackageRecipeInfo;

public final class ProviderSnapshot {
    public String name = "";
    public String customName = "";
    public String dimension = "minecraft:overworld";
    public BlockPos pos = BlockPos.ZERO;
    public ResourceLocation icon;
    public ProviderRole role = ProviderRole.UNKNOWN;
    public boolean holderPresent;
    public boolean active;
    public final List<IPackageRecipeInfo> recipes = new ArrayList<>();
}
