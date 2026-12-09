package fr.julien.packagedautoterminals.registry;

import fr.julien.packagedautoterminals.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PatCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Reference.MOD_ID);

    static {
        TABS.register("terminals", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.packagedautoterminals"))
                .icon(() -> PatItems.TERMINAL.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(PatItems.TERMINAL.get());
                    output.accept(PatItems.WIRELESS_TERMINAL.get());
                }).build());
    }

    private PatCreativeTab() {}
}
