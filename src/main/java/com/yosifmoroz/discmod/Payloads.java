package com.yosifmoroz.discmod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.regex.Pattern;

/** All the packets the mod sends. */
public final class Payloads {
    /** Server -> client packets are capped around 1 MB, so audio goes out in 256 KB pieces. */
    public static final int CHUNK_SIZE = 256 * 1024;
    /** Song ids are 8 hex characters; anything else is rejected (stops path tricks). */
    public static final Pattern ID = Pattern.compile("[0-9a-f]{8}");

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Config.MODID, name));
    }

    public record SongInfo(String id, String title, int slot) {
        public static final StreamCodec<ByteBuf, SongInfo> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SongInfo::id,
                ByteBufCodecs.STRING_UTF8, SongInfo::title,
                ByteBufCodecs.VAR_INT, SongInfo::slot,
                SongInfo::new);
    }

    // ---------- client -> server ----------

    /** "Please download this YouTube link." */
    public record AddSong(String url) implements CustomPacketPayload {
        public static final Type<AddSong> TYPE = typeOf("add_song");
        public static final StreamCodec<ByteBuf, AddSong> CODEC =
                ByteBufCodecs.stringUtf8(512).map(AddSong::new, AddSong::url);
        @Override public Type<AddSong> type() { return TYPE; }
    }

    /** "Give me a disc for this slot." */
    public record GiveDisc(int slot) implements CustomPacketPayload {
        public static final Type<GiveDisc> TYPE = typeOf("give_disc");
        public static final StreamCodec<ByteBuf, GiveDisc> CODEC =
                ByteBufCodecs.VAR_INT.map(GiveDisc::new, GiveDisc::slot);
        @Override public Type<GiveDisc> type() { return TYPE; }
    }

    /** "Delete the song in this slot." */
    public record DeleteSong(int slot) implements CustomPacketPayload {
        public static final Type<DeleteSong> TYPE = typeOf("delete_song");
        public static final StreamCodec<ByteBuf, DeleteSong> CODEC =
                ByteBufCodecs.VAR_INT.map(DeleteSong::new, DeleteSong::slot);
        @Override public Type<DeleteSong> type() { return TYPE; }
    }

    /** "I don't have this song's audio yet, send it." */
    public record RequestSong(String id) implements CustomPacketPayload {
        public static final Type<RequestSong> TYPE = typeOf("request_song");
        public static final StreamCodec<ByteBuf, RequestSong> CODEC =
                ByteBufCodecs.stringUtf8(32).map(RequestSong::new, RequestSong::id);
        @Override public Type<RequestSong> type() { return TYPE; }
    }

    // ---------- server -> client ----------

    /** The server's full song list (which song is in which slot). */
    public record SongList(List<SongInfo> songs) implements CustomPacketPayload {
        public static final Type<SongList> TYPE = typeOf("song_list");
        public static final StreamCodec<ByteBuf, SongList> CODEC =
                SongInfo.CODEC.apply(ByteBufCodecs.list()).map(SongList::new, SongList::songs);
        @Override public Type<SongList> type() { return TYPE; }
    }

    /** One piece of a song's .ogg file. */
    public record SongChunk(String id, int index, int total, byte[] data) implements CustomPacketPayload {
        public static final Type<SongChunk> TYPE = typeOf("song_chunk");
        public static final StreamCodec<ByteBuf, SongChunk> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), SongChunk::id,
                ByteBufCodecs.VAR_INT, SongChunk::index,
                ByteBufCodecs.VAR_INT, SongChunk::total,
                ByteBufCodecs.byteArray(CHUNK_SIZE + 16), SongChunk::data,
                SongChunk::new);
        @Override public Type<SongChunk> type() { return TYPE; }
    }

    /** A status line for the song screen ("Downloading...", "Failed: ..."). */
    public record Status(String message) implements CustomPacketPayload {
        public static final Type<Status> TYPE = typeOf("status");
        public static final StreamCodec<ByteBuf, Status> CODEC =
                ByteBufCodecs.stringUtf8(512).map(Status::new, Status::message);
        @Override public Type<Status> type() { return TYPE; }
    }

    private Payloads() {}
}
