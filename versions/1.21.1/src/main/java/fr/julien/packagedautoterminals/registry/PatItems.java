package fr.julien.packagedautoterminals.registry;

import appeng.items.parts.PartItem;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.part.PatTerminalPart;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class PatItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Reference.MOD_ID);
    public static final DeferredHolder<Item, PartItem<PatTerminalPart>> TERMINAL = ITEMS.register("pat_terminal",
            () -> new PartItem<>(new Item.Properties(), PatTerminalPart.class, PatTerminalPart::new));
    public static final DeferredHolder<Item, fr.julien.packagedautoterminals.item.WirelessPatTerminalItem> WIRELESS_TERMINAL = ITEMS.register("wireless_pat_terminal",
            () -> new fr.julien.packagedautoterminals.item.WirelessPatTerminalItem(new Item.Properties()));

    private PatItems() {}
}
