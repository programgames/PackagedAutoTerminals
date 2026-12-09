package fr.julien.packagedautoterminals.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import fr.julien.packagedautoterminals.Reference;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Ordered, clientbound fragments. Each receiver belongs to one open menu. */
public record TerminalFrame(int menuId, boolean first, boolean last, byte[] bytes) implements CustomPacketPayload {
    public static final Type<TerminalFrame> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            Reference.MOD_ID, "terminal_frame"));
    public static final StreamCodec<FriendlyByteBuf, TerminalFrame> CODEC = StreamCodec.ofMember(TerminalFrame::encode, TerminalFrame::decode);

    @Override public Type<TerminalFrame> type() { return TYPE; }

    public static final int PAYLOAD_LIMIT = 64 * 1024;

    public static void send(int menuId, TerminalSync.Update update, Consumer<TerminalFrame> send) {
        var buffer = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(buffer)) {
            output.writeUTF(update.key());
            output.writeBoolean(update.value() != null);
            if (update.value() != null) NbtIo.write(update.value(), output);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        byte[] data = buffer.toByteArray();
        for (int start = 0; start < data.length;) {
            int end = start + Math.min(PAYLOAD_LIMIT, data.length - start);
            send.accept(new TerminalFrame(menuId, start == 0, end == data.length, Arrays.copyOfRange(data, start, end)));
            start = end;
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeBoolean(first);
        buffer.writeBoolean(last);
        buffer.writeByteArray(bytes);
    }

    public static TerminalFrame decode(FriendlyByteBuf buffer) {
        return new TerminalFrame(buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readByteArray(PAYLOAD_LIMIT));
    }

    public static final class Receiver {
        private ByteArrayOutputStream pending;

        public void receive(TerminalFrame frame, Consumer<TerminalSync.Update> apply) {
            if (frame.first()) pending = new ByteArrayOutputStream(frame.bytes().length);
            if (pending == null) return;
            pending.writeBytes(frame.bytes());
            if (!frame.last()) return;
            var input = new DataInputStream(new ByteArrayInputStream(pending.toByteArray()));
            pending = null;
            try {
                String key = input.readUTF();
                CompoundTag value = input.readBoolean() ? NbtIo.read(input, net.minecraft.nbt.NbtAccounter.create(8 * 1024 * 1024)) : null;
                apply.accept(new TerminalSync.Update(key, value));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
