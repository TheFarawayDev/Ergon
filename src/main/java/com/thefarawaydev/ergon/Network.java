package com.thefarawaydev.ergon;

import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.List;
//#if MC>=12100
//$$ import net.minecraft.network.RegistryFriendlyByteBuf;
//$$ import net.minecraft.network.codec.StreamCodec;
//$$ import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//$$ import net.neoforged.neoforge.network.PacketDistributor;
//$$ import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
//#else
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
//#endif

/** Sends the server's patterns to players, so names, colours and recipe pages match the server's datapacks. */
public final class Network {
    private Network() {}

    //#if MC>=12100
    //$$ public record PatternList(List<Pattern> patterns) implements CustomPacketPayload {
    //$$     public static final Type<PatternList> TYPE = new Type<>(Compat.id("patterns"));
    //$$     public static final StreamCodec<RegistryFriendlyByteBuf, PatternList> CODEC =
    //$$             StreamCodec.of((buf, msg) -> Patterns.write(buf, msg.patterns()), buf -> new PatternList(Patterns.read(buf)));
    //$$
    //$$     @Override
    //$$     public Type<PatternList> type() {
    //$$         return TYPE;
    //$$     }
    //$$ }
    //$$
    //$$ static void register(IEventBus bus) {
    //$$     bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
    //$$             .playToClient(PatternList.TYPE, PatternList.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> Patterns.receive(msg.patterns()))));
    //$$ }
    //$$
    //$$ static void sendPatterns(ServerPlayer player) {
    //$$     PacketDistributor.sendToPlayer(player, new PatternList(List.copyOf(Patterns.all())));
    //$$ }
    //#else
    private record PatternList(List<Pattern> patterns) {}

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Compat.id("main"), () -> "1", "1"::equals, "1"::equals);

    static void register(IEventBus bus) {
        CHANNEL.registerMessage(0, PatternList.class, (PatternList msg, FriendlyByteBuf buf) -> Patterns.write(buf, msg.patterns()), buf -> new PatternList(Patterns.read(buf)),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> Patterns.receive(msg.patterns()));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void sendPatterns(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PatternList(List.copyOf(Patterns.all())));
    }
    //#endif
}
