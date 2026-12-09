package fr.julien.packagedautoterminals.common;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import fr.julien.packagedautoterminals.Reference;

@EventBusSubscriber(modid = Reference.MOD_ID)
public final class GroupNames extends SavedData {
    public static final int MAX_LENGTH = 32;
    private record Key(String dimension, BlockPos pos) {}
    private final Map<Key, String> names = new HashMap<>();

    public static GroupNames get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(GroupNames::new, (tag, registries) -> load(tag), null), "packagedautoterminals_names");
    }

    public String get(String dimension, BlockPos pos) {
        return names.getOrDefault(new Key(dimension, pos), "");
    }

    public void set(String dimension, BlockPos pos, String value) {
        String name = sanitize(value);
        if (name.isEmpty()) {
            remove(dimension, pos);
        } else if (!name.equals(names.put(new Key(dimension, pos.immutable()), name))) {
            setDirty();
        }
    }

    public void remove(String dimension, BlockPos pos) {
        if (names.remove(new Key(dimension, pos)) != null) setDirty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            get(level).remove(level.dimension().location().toString(), event.getPos());
        }
    }

    public static String sanitize(String name) {
        if (name == null) return "";
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < name.length();) {
            int c = name.codePointAt(i);
            i += Character.charCount(c);
            if (c == 0xa7) {
                if (i < name.length()) i += Character.charCount(name.codePointAt(i));
            } else if (!Character.isISOControl(c)) {
                if (result.length() + Character.charCount(c) > MAX_LENGTH) break;
                result.appendCodePoint(c);
            }
        }
        return result.toString().trim();
    }

    @Override
    public CompoundTag save(CompoundTag root, net.minecraft.core.HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        names.forEach((key, name) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Dim", key.dimension());
            entry.putLong("Pos", key.pos().asLong());
            entry.putString("Name", name);
            entries.add(entry);
        });
        root.put("Entries", entries);
        return root;
    }

    public static GroupNames load(CompoundTag root) {
        GroupNames result = new GroupNames();
        for (Tag tag : root.getList("Entries", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) tag;
            String name = sanitize(entry.getString("Name"));
            if (!name.isEmpty()) {
                String dimension = entry.contains("Dim", Tag.TAG_STRING) ? entry.getString("Dim") : "minecraft:overworld";
                result.names.put(new Key(dimension, BlockPos.of(entry.getLong("Pos"))), name);
            }
        }
        return result;
    }
}
