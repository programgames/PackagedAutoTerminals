package fr.julien.packagedautoterminals.network;

import java.util.LinkedHashMap;
import java.util.Map;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.PackagedAutoApi;

/** An editor fill carries ghost ingredients, addressed by Encoder slot index. */
public record EditorFill(int menuId, ResourceLocation type, Map<Integer,ItemStack> stacks) {
    private static final int LIMIT = 32767 - 5;

    public boolean fits() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            encode(this,buffer);
            return buffer.readableBytes() <= LIMIT;
        } finally {
            buffer.release();
        }
    }

    static void encode(EditorFill fill,FriendlyByteBuf buffer) {
        buffer.writeVarInt(fill.menuId);
        buffer.writeResourceLocation(fill.type);
        buffer.writeVarInt(fill.stacks.size());
        for (var entry : fill.stacks.entrySet()) {
            buffer.writeByte(entry.getKey());
            PackagedAutoApi.instance().miscHelper().writeItemWithLargeCount(buffer,entry.getValue());
        }
    }

    static EditorFill decode(FriendlyByteBuf buffer) {
        if (buffer.readableBytes()>LIMIT) throw new IllegalArgumentException("Editor fill exceeds packet limit");
        int menu=buffer.readVarInt();
        var type=buffer.readResourceLocation();
        int size=buffer.readVarInt();
        if (size<1 || size>90) throw new IllegalArgumentException("Invalid editor fill size");
        Map<Integer,ItemStack> result=new LinkedHashMap<>();
        for (int i=0;i<size;i++) {
            int slot=buffer.readUnsignedByte();
            if (slot>=90 || result.containsKey(slot)) throw new IllegalArgumentException("Invalid editor slot");
            result.put(slot,PackagedAutoApi.instance().miscHelper().readItemWithLargeCount(buffer));
        }
        return new EditorFill(menu,type,result);
    }
}
