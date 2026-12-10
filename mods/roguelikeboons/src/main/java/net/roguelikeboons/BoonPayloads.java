package net.roguelikeboons;

import net.roguelikeboons.RoguelikeBoons;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The choice on the screen: the server sends the cards, the client sends back the one picked. */
public final class BoonPayloads {
    private BoonPayloads() {}

    /** One card: the boon id, its rarity, an icon, the player's level of it and its top level (0 for a gift). */
    public record Card(String id, int rarity, ItemStack icon, int level, int maxLevel) {
        static final StreamCodec<RegistryFriendlyByteBuf, Card> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Card::id,
                ByteBufCodecs.VAR_INT, Card::rarity,
                ItemStack.OPTIONAL_STREAM_CODEC, Card::icon,
                ByteBufCodecs.VAR_INT, Card::level,
                ByteBufCodecs.VAR_INT, Card::maxLevel,
                Card::new);
    }

    /** The oldest waiting offer (no cards: none waits) and how many more wait behind it. */
    public record Offer(List<Card> cards, int more) implements CustomPacketPayload {
        public static final Type<Offer> TYPE = new Type<>(RoguelikeBoons.id("boon_offer"));
        static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.composite(
                Card.STREAM_CODEC.apply(ByteBufCodecs.list(3)), Offer::cards,
                ByteBufCodecs.VAR_INT, Offer::more,
                Offer::new);

        @Override
        public Type<Offer> type() {
            return TYPE;
        }
    }

    /** What the client needs to know about its own boons: the pocket rows. */
    public record State(int pocketRows) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RoguelikeBoons.id("boon_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::pocketRows, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** One known beacon: its number in the player's list, name, dimension and position. */
    public record BeaconEntry(int index, String name, String dimension, int x, int y, int z) {
        static final StreamCodec<RegistryFriendlyByteBuf, BeaconEntry> STREAM_CODEC = StreamCodec.of(
                (buf, e) -> {
                    buf.writeVarInt(e.index()); buf.writeUtf(e.name()); buf.writeUtf(e.dimension());
                    buf.writeVarInt(e.x()); buf.writeVarInt(e.y()); buf.writeVarInt(e.z());
                },
                buf -> new BeaconEntry(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
    }

    /** The Beacon Path list, and the seconds until it may be used again. */
    public record BeaconList(List<BeaconEntry> beacons, int cooldown) implements CustomPacketPayload {
        public static final Type<BeaconList> TYPE = new Type<>(RoguelikeBoons.id("beacon_list"));
        static final StreamCodec<RegistryFriendlyByteBuf, BeaconList> STREAM_CODEC = StreamCodec.composite(
                BeaconEntry.STREAM_CODEC.apply(ByteBufCodecs.list(64)), BeaconList::beacons,
                ByteBufCodecs.VAR_INT, BeaconList::cooldown,
                BeaconList::new);

        @Override
        public Type<BeaconList> type() {
            return TYPE;
        }
    }

    public record Travel(int index) implements CustomPacketPayload {
        public static final Type<Travel> TYPE = new Type<>(RoguelikeBoons.id("beacon_travel"));
        static final StreamCodec<RegistryFriendlyByteBuf, Travel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Travel::index, Travel::new);

        @Override
        public Type<Travel> type() {
            return TYPE;
        }
    }

    /** Set by the client side to show the Beacon Path list. */
    public static java.util.function.Consumer<BeaconList> beaconListHandler = list -> {};

    public record Choose(String id) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(RoguelikeBoons.id("boon_choose"));
        static final StreamCodec<RegistryFriendlyByteBuf, Choose> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Choose::id, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** Set by the client side to show an offer. */
    public static java.util.function.Consumer<Offer> clientHandler = offer -> {};

    /** Unopened loot chests near the player (Treasure Sense). */
    public record Chests(List<net.minecraft.core.BlockPos> positions) implements CustomPacketPayload {
        public static final Type<Chests> TYPE = new Type<>(RoguelikeBoons.id("treasure_chests"));
        static final StreamCodec<RegistryFriendlyByteBuf, Chests> STREAM_CODEC = StreamCodec.composite(
                net.minecraft.core.BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(TreasureSense.MAX)), Chests::positions,
                Chests::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static java.util.function.Consumer<Chests> chestsHandler = chests -> {};

    /** The client pressed the Treasure Sense key. */
    public record Scan() implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(RoguelikeBoons.id("treasure_scan"));
        static final StreamCodec<RegistryFriendlyByteBuf, Scan> STREAM_CODEC = StreamCodec.unit(new Scan());

        @Override
        public Type<Scan> type() {
            return TYPE;
        }
    }

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Offer.TYPE, Offer.STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
        registrar.playToClient(State.TYPE, State.STREAM_CODEC, (payload, context) -> Pocket.clientRows = payload.pocketRows());
        registrar.playToClient(BeaconList.TYPE, BeaconList.STREAM_CODEC, (payload, context) -> beaconListHandler.accept(payload));
        registrar.playToClient(Chests.TYPE, Chests.STREAM_CODEC, (payload, context) -> chestsHandler.accept(payload));
        registrar.playToServer(Travel.TYPE, Travel.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) BeaconPath.travel(player, payload.index());
        });
        registrar.playToServer(Scan.TYPE, Scan.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) TreasureSense.scan(player);
        });
        registrar.playToServer(Choose.TYPE, Choose.STREAM_CODEC, (payload, context) -> {
            ResourceLocation id = ResourceLocation.tryParse(payload.id());
            if (id != null && context.player() instanceof ServerPlayer player) {
                Boons.choose(player, id);
            }
        });
    }
}
