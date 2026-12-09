package fr.julien.packagedautoterminals.network;

import java.util.LinkedHashMap;
import java.util.Map;
import io.netty.buffer.Unpooled;
import fr.julien.packagedautoterminals.Reference;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** An editor fill carries ghost ingredients, addressed by Encoder slot index. */
public record EditorFill(int menuId, ResourceLocation recipeType, Map<Integer,ItemStack> stacks) implements CustomPacketPayload {
    public static final Type<EditorFill> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            Reference.MOD_ID, "editor_fill"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EditorFill> CODEC = StreamCodec.ofMember(EditorFill::encode, EditorFill::decode);

    @Override public Type<EditorFill> type() { return TYPE; }

    private static final int LIMIT = 32767 - 5;

    public boolean fits(net.minecraft.core.RegistryAccess registries) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            encode(buffer);
            return buffer.readableBytes() <= LIMIT;
        } finally {
            buffer.release();
        }
    }

    void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeResourceLocation(recipeType);
        buffer.writeVarInt(stacks.size());
        for (var entry : stacks.entrySet()) {
            buffer.writeByte(entry.getKey());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, entry.getValue());
        }
    }

    static EditorFill decode(RegistryFriendlyByteBuf buffer) {
        if (buffer.readableBytes()>LIMIT) throw new IllegalArgumentException("Editor fill exceeds packet limit");
        int menu=buffer.readVarInt();
        var type=buffer.readResourceLocation();
        int size=buffer.readVarInt();
        if (size<1 || size>90) throw new IllegalArgumentException("Invalid editor fill size");
        Map<Integer,ItemStack> result=new LinkedHashMap<>();
        for (int i=0;i<size;i++) {
            int slot=buffer.readUnsignedByte();
            if (slot>=90 || result.containsKey(slot)) throw new IllegalArgumentException("Invalid editor slot");
            result.put(slot,ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
        }
        return new EditorFill(menu,type,result);
    }
}
