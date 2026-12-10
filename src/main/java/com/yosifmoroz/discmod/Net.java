package com.yosifmoroz.discmod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = Config.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Net {
    private static final String PROTOCOL = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Config.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(Net::register);
    }

    private static void register() {
        int id = 0;

        // client -> server
        CHANNEL.messageBuilder(Messages.AddSong.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Messages.AddSong::encode).decoder(Messages.AddSong::decode)
                .consumerMainThread(ServerSongs::onAddSong).add();
        CHANNEL.messageBuilder(Messages.GiveDisc.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Messages.GiveDisc::encode).decoder(Messages.GiveDisc::decode)
                .consumerMainThread(ServerSongs::onGiveDisc).add();
        CHANNEL.messageBuilder(Messages.DeleteSong.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Messages.DeleteSong::encode).decoder(Messages.DeleteSong::decode)
                .consumerMainThread(ServerSongs::onDeleteSong).add();
        CHANNEL.messageBuilder(Messages.RequestSong.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Messages.RequestSong::encode).decoder(Messages.RequestSong::decode)
                .consumerMainThread(ServerSongs::onRequestSong).add();

        // server -> client. DistExecutor so a dedicated server never loads client classes.
        CHANNEL.messageBuilder(Messages.SongList.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Messages.SongList::encode).decoder(Messages.SongList::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSongs.onList(m)))
                .add();
        CHANNEL.messageBuilder(Messages.SongChunk.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Messages.SongChunk::encode).decoder(Messages.SongChunk::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSongs.onChunk(m)))
                .add();
        CHANNEL.messageBuilder(Messages.Status.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Messages.Status::encode).decoder(Messages.Status::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSongs.onStatus(m)))
                .add();
    }

    public static void toPlayer(ServerPlayer sp, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), msg);
    }

    public static void toAll(Object msg) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
    }

    public static void toServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    private Net() {}
}
