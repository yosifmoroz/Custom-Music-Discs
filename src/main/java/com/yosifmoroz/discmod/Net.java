package com.yosifmoroz.discmod;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Config.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Net {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("3");

        // client -> server
        r.playToServer(Payloads.AddSong.TYPE, Payloads.AddSong.CODEC, ServerSongs::onAddSong);
        r.playToServer(Payloads.GiveDisc.TYPE, Payloads.GiveDisc.CODEC, ServerSongs::onGiveDisc);
        r.playToServer(Payloads.DeleteSong.TYPE, Payloads.DeleteSong.CODEC, ServerSongs::onDeleteSong);
        r.playToServer(Payloads.RequestSong.TYPE, Payloads.RequestSong.CODEC, ServerSongs::onRequestSong);

        // server -> client. Lambdas (not ClientSongs::x) so a dedicated server never loads client classes.
        r.playToClient(Payloads.SongList.TYPE, Payloads.SongList.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSongs.onList(p)));
        r.playToClient(Payloads.SongChunk.TYPE, Payloads.SongChunk.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSongs.onChunk(p)));
        r.playToClient(Payloads.Status.TYPE, Payloads.Status.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSongs.onStatus(p)));
    }
}
