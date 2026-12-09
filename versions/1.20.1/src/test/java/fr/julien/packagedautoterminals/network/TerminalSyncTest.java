package fr.julien.packagedautoterminals.network;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.Test;

public class TerminalSyncTest {
    private final Map<String, CompoundTag> client = new HashMap<>();
    private final TerminalFrame.Receiver receiver = new TerminalFrame.Receiver();
    private int frames;

    private void roundTrip(TerminalSync.Update update) {
        TerminalFrame.send(3, update, frame -> {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                frame.encode(buffer);
                assertTrue(buffer.readableBytes() < 1024 * 1024);
                TerminalFrame copy = TerminalFrame.decode(buffer);
                assertEquals(3, copy.menuId());
                assertEquals(0, buffer.readableBytes());
                receiver.receive(copy, change -> {
                    if (change.clearsMenu()) client.clear();
                    else if (change.value() == null) client.remove(change.key());
                    else client.put(change.key(), change.value());
                });
                frames++;
            } finally {
                buffer.release();
            }
        });
    }

    @Test
    public void sixtyPairsShareListsAndOnlyChangesTravel() {
        var sync = new TerminalSync();
        var providers = new ArrayList<TerminalSync.Provider>();
        for (int pair = 0; pair < 60; pair++) {
            ListTag recipes = new ListTag();
            for (int i = 0; i < 20; i++) {
                CompoundTag recipe = new CompoundTag();
                recipe.putString("RecipeType", "packagedauto:processing");
                recipe.put("Input", item("minecraft:iron_ingot", pair + 1));
                recipe.put("Output", item("minecraft:iron_nugget", i + 1));
                recipes.add(recipe);
            }
            providers.add(new TerminalSync.Provider("p/" + pair + "/pack", new CompoundTag(), recipes));
            providers.add(new TerminalSync.Provider("p/" + pair + "/unpack", new CompoundTag(), recipes.copy()));
        }
        client.put("stale", new CompoundTag());
        sync.publish(providers, Map.of(), this::roundTrip);
        assertEquals(181, frames);
        assertEquals(180, client.size());
        for (var provider : providers) {
            var list = client.get(client.get(provider.key()).getString("list")).getList("recipes", 10);
            assertEquals(provider.recipes(), list);
        }
        sync.publish(providers, Map.of(), this::roundTrip);
        assertEquals(181, frames);
        var old = providers.get(0);
        ListTag edited = old.recipes().copy();
        edited.getCompound(0).put("Output", item("minecraft:gold_nugget", 2));
        providers.set(0, new TerminalSync.Provider(old.key(), old.fields(), edited));
        sync.publish(providers, Map.of(), this::roundTrip);
        assertEquals(183, frames);
        assertEquals(edited, client.get(client.get(old.key()).getString("list")).getList("recipes", 10));
        assertEquals(old.recipes(), client.get(client.get("p/0/unpack").getString("list")).getList("recipes", 10));
        providers.remove(0);
        sync.publish(providers, Map.of(), this::roundTrip);
        assertEquals(185, frames);
        assertFalse(client.containsKey("p/0/pack"));
        var changed = new CompoundTag();
        changed.putBoolean("busy", true);
        sync.publish(List.of(), Map.of("m/crafter", changed), this::roundTrip);
        assertEquals(Map.of("m/crafter", changed), client);
    }

    private static ListTag item(String id, int count) {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", id);
        stack.putByte("Count", (byte) count);
        stack.putByte("Index", (byte) 0);
        ListTag list = new ListTag();
        list.add(stack);
        return list;
    }

    @Test
    public void oversizedRecipeListArrivesIntactInBoundedFrames() {
        CompoundTag tag = new CompoundTag();
        byte[] bytes = new byte[1200000];
        new java.util.Random(42).nextBytes(bytes);
        tag.putByteArray("data", bytes);
        roundTrip(new TerminalSync.Update("r/1", tag));
        assertTrue(frames > 1);
        assertEquals(tag, client.get("r/1"));
    }
}
