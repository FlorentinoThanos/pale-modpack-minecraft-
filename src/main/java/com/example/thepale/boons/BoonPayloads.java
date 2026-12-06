package com.example.thepale.boons;

import com.example.thepale.ThePale;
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
        public static final Type<Offer> TYPE = new Type<>(ThePale.id("boon_offer"));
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
        public static final Type<State> TYPE = new Type<>(ThePale.id("boon_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::pocketRows, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public record Choose(String id) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ThePale.id("boon_choose"));
        static final StreamCodec<RegistryFriendlyByteBuf, Choose> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Choose::id, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** Set by the client side to show an offer. */
    public static java.util.function.Consumer<Offer> clientHandler = offer -> {};

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Offer.TYPE, Offer.STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
        registrar.playToClient(State.TYPE, State.STREAM_CODEC, (payload, context) -> Pocket.clientRows = payload.pocketRows());
        registrar.playToServer(Choose.TYPE, Choose.STREAM_CODEC, (payload, context) -> {
            ResourceLocation id = ResourceLocation.tryParse(payload.id());
            if (id != null && context.player() instanceof ServerPlayer player) {
                Boons.choose(player, id);
            }
        });
    }
}
