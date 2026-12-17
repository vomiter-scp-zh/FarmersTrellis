package com.vomiter.farmerstrellis.network;

import static com.vomiter.farmerstrellis.FarmersTrellis.id;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vomiter.farmerstrellis.common.DataManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class TrellisNetWork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL =
            NetworkRegistry.newSimpleChannel(
                    id("definitions"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void init() {
        CHANNEL.messageBuilder(CropDataSnapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CropDataSnapshot::write)
                .decoder(CropDataSnapshot::read)
                .consumerMainThread(CropDataSnapshot::receive)
                .add();
        var events = MinecraftForge.EVENT_BUS;
        events.addListener(TrellisNetWork::sync);
    }

    private static void sync(OnDatapackSyncEvent event) {
        var packet = new CropDataSnapshot(DataManager.SERVER.snapshot());
        if (event.getPlayer() == null) CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
        else CHANNEL.send(PacketDistributor.PLAYER.with(event::getPlayer), packet);
    }

    private record CropDataSnapshot(JsonObject json) {
        void write(FriendlyByteBuf buf) {
            buf.writeUtf(json.toString(), 1000000);
        }

        static CropDataSnapshot read(FriendlyByteBuf buf) {
            return new CropDataSnapshot(JsonParser.parseString(buf.readUtf(1000000)).getAsJsonObject());
        }

        void receive(Supplier<NetworkEvent.Context> context) {
            DataManager.CLIENT.load(json);
        }
    }

}
