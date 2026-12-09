package fr.julien.packagedautoterminals.network;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Each key identifies one machine or one distinct recipe list in this open menu. */
public final class TerminalSync {
    public record Update(String key, CompoundTag value) {
        public boolean clearsMenu() { return key.isEmpty(); }
    }

    public record Provider(String key, CompoundTag fields, ListTag recipes) {}

    private Map<String, CompoundTag> previous = Map.of();
    private Map<ListTag, String> recipeKeys = Map.of();
    private long nextRecipeKey;
    private boolean initial = true;

    public void publish(List<Provider> providers, Map<String, CompoundTag> machines, Consumer<Update> send) {
        Map<ListTag, String> used = new HashMap<>();
        Map<String, CompoundTag> current = new LinkedHashMap<>();
        for (Provider provider : providers) {
            String key = used.computeIfAbsent(provider.recipes(), recipes -> {
                String existing = recipeKeys.get(recipes);
                String id = existing != null ? existing : "r/" + nextRecipeKey++;
                CompoundTag data = new CompoundTag();
                data.put("recipes", recipes);
                current.put(id, data);
                return id;
            });
            CompoundTag row = provider.fields().copy();
            row.putString("list", key);
            current.put(provider.key(), row);
        }
        current.putAll(machines);
        if (initial) send.accept(new Update("", null));
        current.forEach((key, value) -> {
            if (!value.equals(previous.get(key))) send.accept(new Update(key, value));
        });
        for (String key : previous.keySet()) {
            if (!current.containsKey(key)) send.accept(new Update(key, null));
        }
        previous = current;
        recipeKeys = used;
        initial = false;
    }
}
