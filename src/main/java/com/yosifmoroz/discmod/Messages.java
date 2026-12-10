package com.yosifmoroz.discmod;

import net.minecraft.network.FriendlyByteBuf;

import java.util.List;
import java.util.regex.Pattern;

/** All the packets the mod sends. */
public final class Messages {
    /** Server -> client packets are capped around 1 MB, so audio goes out in 256 KB pieces. */
    public static final int CHUNK_SIZE = 256 * 1024;
    /** Song ids are 8 hex characters; anything else is rejected (stops path tricks). */
    public static final Pattern ID = Pattern.compile("[0-9a-f]{8}");

    public record SongInfo(String id, String title, int slot) {}

    // ---------- client -> server ----------

    public record AddSong(String url) {
        public void encode(FriendlyByteBuf b) { b.writeUtf(url, 512); }
        public static AddSong decode(FriendlyByteBuf b) { return new AddSong(b.readUtf(512)); }
    }

    public record GiveDisc(int slot) {
        public void encode(FriendlyByteBuf b) { b.writeVarInt(slot); }
        public static GiveDisc decode(FriendlyByteBuf b) { return new GiveDisc(b.readVarInt()); }
    }

    public record DeleteSong(int slot) {
        public void encode(FriendlyByteBuf b) { b.writeVarInt(slot); }
        public static DeleteSong decode(FriendlyByteBuf b) { return new DeleteSong(b.readVarInt()); }
    }

    public record RequestSong(String id) {
        public void encode(FriendlyByteBuf b) { b.writeUtf(id, 32); }
        public static RequestSong decode(FriendlyByteBuf b) { return new RequestSong(b.readUtf(32)); }
    }

    // ---------- server -> client ----------

    public record SongList(List<SongInfo> songs) {
        public void encode(FriendlyByteBuf b) {
            b.writeCollection(songs, (buf, s) -> {
                buf.writeUtf(s.id(), 32);
                buf.writeUtf(s.title(), 256);
                buf.writeVarInt(s.slot());
            });
        }
        public static SongList decode(FriendlyByteBuf b) {
            return new SongList(b.readList(buf -> new SongInfo(buf.readUtf(32), buf.readUtf(256), buf.readVarInt())));
        }
    }

    public record SongChunk(String id, int index, int total, byte[] data) {
        public void encode(FriendlyByteBuf b) {
            b.writeUtf(id, 32);
            b.writeVarInt(index);
            b.writeVarInt(total);
            b.writeByteArray(data);
        }
        public static SongChunk decode(FriendlyByteBuf b) {
            return new SongChunk(b.readUtf(32), b.readVarInt(), b.readVarInt(), b.readByteArray(CHUNK_SIZE + 16));
        }
    }

    public record Status(String message) {
        public void encode(FriendlyByteBuf b) { b.writeUtf(message, 512); }
        public static Status decode(FriendlyByteBuf b) { return new Status(b.readUtf(512)); }
    }

    private Messages() {}
}
