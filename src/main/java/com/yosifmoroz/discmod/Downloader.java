package com.yosifmoroz.discmod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Runs yt-dlp on the server. Needs yt-dlp and ffmpeg on the server machine's PATH. */
public final class Downloader {
    public record Result(String id, String title) {}

    public static Result download(String url, Path audioDir, int maxSeconds, long maxBytes) throws Exception {
        String id = UUID.randomUUID().toString().substring(0, 8);
        Files.createDirectories(audioDir);
        Path out = audioDir.resolve(id + ".%(ext)s");
        Path ogg = audioDir.resolve(id + ".ogg");

        ProcessBuilder pb = new ProcessBuilder("yt-dlp",
                "--no-playlist", "--encoding", "utf-8",
                "-x", "--audio-format", "vorbis", "--audio-quality", "5",
                "--postprocessor-args", "ExtractAudio:-ac 1",
                "--match-filter", "duration <= " + maxSeconds + " & !is_live",
                "--no-simulate", "--print", "%(title)s",
                "-o", out.toString(),
                "--", url); // "--" = the link can never be read as a yt-dlp option
        // yt-dlp's messages go to a log file in the world's discmod_songs folder, for debugging.
        pb.redirectError(audioDir.resolve("yt-dlp-last.log").toFile());

        Process p;
        try {
            p = pb.start();
        } catch (IOException ex) {
            throw new IOException("yt-dlp isn't installed on the server");
        }

        List<String> lines;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            lines = r.lines().filter(l -> !l.isBlank()).toList();
        }
        int code = p.waitFor();

        if (code != 0) throw new IOException("yt-dlp failed (see yt-dlp-last.log on the server)");
        if (lines.isEmpty())
            throw new IOException("Skipped: video is longer than " + (maxSeconds / 60) + " min or is a livestream");
        if (!Files.exists(ogg)) throw new IOException("No .ogg produced (is ffmpeg installed on the server?)");
        if (Files.size(ogg) > maxBytes) {
            Files.deleteIfExists(ogg);
            throw new IOException("Song file is too big");
        }

        String title = lines.get(0);
        if (title.length() > 100) title = title.substring(0, 100);
        return new Result(id, title);
    }

    private Downloader() {}
}
