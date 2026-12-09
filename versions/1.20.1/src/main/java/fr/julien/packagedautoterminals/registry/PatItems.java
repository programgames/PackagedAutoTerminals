package fr.julien.packagedautoterminals.registry;

import appeng.items.parts.PartItem;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PatItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Reference.MOD_ID);
    public static final RegistryObject<PartItem<PatTerminalPart>> TERMINAL = ITEMS.register("pat_terminal",
            () -> new PartItem<>(new Item.Properties(), PatTerminalPart.class, PatTerminalPart::new));
    public static final RegistryObject<fr.julien.packagedautoterminals.item.WirelessPatTerminalItem> WIRELESS_TERMINAL = ITEMS.register("wireless_pat_terminal",
            () -> new fr.julien.packagedautoterminals.item.WirelessPatTerminalItem(new Item.Properties()));

    private PatItems() {}
}
