package com.yosifmoroz.discmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SongScreen extends Screen {
    private static final int PER_PAGE = 6;
    private EditBox url;
    private int page;
    /** Slot whose delete button was clicked once and is waiting for a second click. -1 = none. */
    private int confirmSlot = -1;

    public SongScreen() {
        super(Component.literal("Song Discs"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        String typed = url == null ? "" : url.getValue();

        url = new EditBox(font, cx - 150, 30, 300, 20, Component.literal("YouTube URL"));
        url.setMaxLength(300);
        url.setHint(Component.literal("Paste YouTube link..."));
        url.setValue(typed);
        addRenderableWidget(url);

        addRenderableWidget(Button.builder(Component.literal("Download"), b -> {
            String link = url.getValue().trim();
            if (link.isEmpty()) return;
            PacketDistributor.sendToServer(new Payloads.AddSong(link));
            url.setValue("");
        }).bounds(cx - 50, 56, 100, 20).build());

        // Newest songs first.
        List<Payloads.SongInfo> songs = new ArrayList<>(ClientSongs.songs());
        Collections.reverse(songs);
        int pages = Math.max(1, (songs.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));

        int y = 100;
        for (int i = page * PER_PAGE; i < Math.min(songs.size(), (page + 1) * PER_PAGE); i++) {
            Payloads.SongInfo s = songs.get(i);

            addRenderableWidget(Button.builder(Component.literal(s.title()),
                            b -> PacketDistributor.sendToServer(new Payloads.GiveDisc(s.slot())))
                    .bounds(cx - 150, y, 256, 20)
                    .tooltip(Tooltip.create(Component.literal("Get a disc of this song")))
                    .build());

            boolean confirming = confirmSlot == s.slot();
            addRenderableWidget(Button.builder(Component.literal(confirming ? "Sure?" : "X"), b -> {
                        if (confirmSlot == s.slot()) {
                            PacketDistributor.sendToServer(new Payloads.DeleteSong(s.slot()));
                            confirmSlot = -1;
                        } else {
                            confirmSlot = s.slot();
                        }
                        rebuildWidgets();
                    })
                    .bounds(cx + 110, y, 40, 20)
                    .tooltip(Tooltip.create(Component.literal(confirming ? "Click again to delete" : "Delete song")))
                    .build());
            y += 24;
        }

        if (pages > 1) {
            int navY = 100 + PER_PAGE * 24 + 4;
            Button prev = Button.builder(Component.literal("<"), b -> { page--; confirmSlot = -1; rebuildWidgets(); })
                    .bounds(cx - 150, navY, 40, 20).build();
            Button next = Button.builder(Component.literal(">"), b -> { page++; confirmSlot = -1; rebuildWidgets(); })
                    .bounds(cx + 110, navY, 40, 20).build();
            prev.active = page > 0;
            next.active = page < pages - 1;
            addRenderableWidget(prev);
            addRenderableWidget(next);
        }
    }

    /** Called when the server's song list changes while this screen is open. */
    public void refresh() {
        confirmSlot = -1;
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        g.drawCenteredString(font, ClientSongs.status(), width / 2, 82, 0xFFFFFF);
        if (ClientSongs.songs().isEmpty())
            g.drawCenteredString(font, "No songs on this server yet", width / 2, 106, 0xAAAAAA);
        else {
            int pages = Math.max(1, (ClientSongs.songs().size() + PER_PAGE - 1) / PER_PAGE);
            if (pages > 1)
                g.drawCenteredString(font, (page + 1) + " / " + pages, width / 2, 100 + PER_PAGE * 24 + 10, 0xAAAAAA);
        }
    }
}
