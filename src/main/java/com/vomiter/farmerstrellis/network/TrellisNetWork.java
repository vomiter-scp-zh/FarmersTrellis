package com.vomiter.farmerstrellis.network;

import static com.vomiter.farmerstrellis.FarmersTrellis.id;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vomiter.farmerstrellis.common.DataManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class TrellisNetWork {
    public static void init(IEventBus bus) {
        bus.addListener(TrellisNetWork::register);
        NeoForge.EVENT_BUS.addListener(TrellisNetWork::sync);
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(CropDataSnapshot.TYPE, CropDataSnapshot.CODEC,
                (payload, context) -> DataManager.CLIENT.load(payload.json(), context.player().registryAccess()));
    }

    private static void sync(OnDatapackSyncEvent event) {
        var packet = new CropDataSnapshot(DataManager.SERVER.snapshot());
        if (event.getPlayer() == null) PacketDistributor.sendToAllPlayers(packet);
        else PacketDistributor.sendToPlayer(event.getPlayer(), packet);
    }

    private record CropDataSnapshot(JsonObject json) implements CustomPacketPayload {
        private static final Type<CropDataSnapshot> TYPE = new Type<>(id("definitions"));
        private static final StreamCodec<RegistryFriendlyByteBuf, CropDataSnapshot> CODEC = StreamCodec.of(
                (buffer, packet) -> buffer.writeUtf(packet.json.toString(), 1000000),
                buffer -> new CropDataSnapshot(JsonParser.parseString(buffer.readUtf(1000000)).getAsJsonObject()));

        @Override
        public Type<CropDataSnapshot> type() {
            return TYPE;
        }
    }
}
