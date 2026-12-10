package net.roguelikeboons;


import net.roguelikeboons.RoguelikeBoons;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Boons: after some quests the player picks one of three random rewards, as in a roguelike.
 *
 * <p>A quest's command reward {@code /boons offer @p} queues an offer; the client shows the choice as soon as no
 * other screen is open (or on the boon key, B). Perks are attribute bonuses and a few special effects, kept by level;
 * on death one random perk level is lost ({@code [boons] levelsLostOnDeath}). Gifts (items) are given at once.
 */
public final class Boons {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RoguelikeBoons.MOD_ID);
    public static final Supplier<AttachmentType<BoonData>> DATA = ATTACHMENTS.register("boons",
            () -> AttachmentType.builder(() -> new BoonData()).serialize(BoonData.CODEC).build());
    public static final Supplier<AttachmentType<Pocket.Items>> POCKET = ATTACHMENTS.register("pocket",
            () -> AttachmentType.serializable(Pocket.Items::new).build());

    private Boons() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static BoonData data(Player player) {
        return player.getData(DATA);
    }

    /** Queues one more choice of three for the player and shows it. */
    public static boolean offer(ServerPlayer player) {
        return offer(player, Boon.Rarity.COMMON);
    }

    /** Queues a choice of three with no card below {@code lowest} (a lucky day: rare and up). */
    public static boolean offer(ServerPlayer player, Boon.Rarity lowest) {
        BoonData data = data(player);
        List<ResourceLocation> cards = BoonPool.draw(data, player.getRandom(), List.of(), lowest);
        if (cards.isEmpty()) return false;
        data.offers().add(new ArrayList<>(cards));
        player.setData(DATA, data);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        sync(player);
        return true;
    }

    /** Sends the oldest waiting offer (cards already maxed out by an earlier choice are drawn again), or none. */
    public static void sync(ServerPlayer player) {
        BoonData data = data(player);
        List<BoonPayloads.Card> cards = new ArrayList<>();
        while (!data.offers().isEmpty()) {
            List<ResourceLocation> offer = data.offers().getFirst();
            List<ResourceLocation> keep = offer.stream()
                    .filter(id -> BoonPool.get(id) != null && BoonPool.available(BoonPool.get(id), data))
                    .toList();
            if (keep.size() < offer.size()) {
                // An offer without common cards (a lucky day's) is filled up without them too.
                boolean noCommon = offer.stream().map(BoonPool::get)
                        .allMatch(boon -> boon != null && boon.rarity() != Boon.Rarity.COMMON);
                offer = BoonPool.draw(data, player.getRandom(), keep, noCommon ? Boon.Rarity.RARE : Boon.Rarity.COMMON);
                data.offers().set(0, new ArrayList<>(offer));
            }
            if (!offer.isEmpty()) {
                for (ResourceLocation id : offer) {
                    Boon boon = BoonPool.get(id);
                    cards.add(new BoonPayloads.Card(id.toString(), boon.rarity().ordinal(), new ItemStack(boon.icon(),
                            boon.kind().equals("item") ? boon.count() : 1), data.level(id), boon.maxLevel()));
                }
                break;
            }
            data.offers().removeFirst();
        }
        Pocket.spill(player);
        // A client without this mod (or a fake player) gets nothing; the offer waits on the server.
        if (!(player instanceof net.neoforged.neoforge.common.util.FakePlayer)
                && player.connection != null && player.connection.hasChannel(BoonPayloads.Offer.TYPE)) {
            PacketDistributor.sendToPlayer(player, new BoonPayloads.State(Pocket.rows(player)));
            PacketDistributor.sendToPlayer(player, new BoonPayloads.Offer(cards, Math.max(0, data.offers().size() - 1)));
        }
    }

    /** The player picked {@code id} from the oldest offer. */
    public static void choose(ServerPlayer player, ResourceLocation id) {
        BoonData data = data(player);
        if (data.offers().isEmpty() || !data.offers().getFirst().contains(id)) {
            sync(player);
            return;
        }
        Boon boon = BoonPool.get(id);
        if (boon == null || !BoonPool.available(boon, data)) {
            sync(player);
            return;
        }
        data.offers().removeFirst();
        grant(player, boon);
        player.setData(DATA, data);
        sync(player);
    }

    public static void grant(ServerPlayer player, Boon boon) {
        BoonData data = data(player);
        Component name = Component.translatable(boon.translationKey()).withColor(boon.rarity().color);
        switch (boon.kind()) {
            case "item" -> give(player, new ItemStack(boon.item(), boon.count()));
            case "loot_table" -> {
                LootTable table = player.server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, boon.lootTable()));
                LootParams params = new LootParams.Builder(player.serverLevel())
                        .withParameter(LootContextParams.THIS_ENTITY, player)
                        .withParameter(LootContextParams.ORIGIN, player.position())
                        .create(LootContextParamSets.GIFT);
                table.getRandomItems(params).forEach(stack -> give(player, stack));
            }
            default -> {
                data.setLevel(boon.id(), data.level(boon.id()) + 1);
                applyAttributes(player);
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        Component message = boon.isPerk()
                ? Component.translatable("message.roguelikeboons.boon.taken.level", name, data.level(boon.id()), boon.maxLevel())
                : Component.translatable("message.roguelikeboons.boon.taken", name);
        player.displayClientMessage(message, true);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
    }

    /** Puts the attribute modifiers of every perk on the player, matching the levels (and takes away dropped ones). */
    public static void applyAttributes(ServerPlayer player) {
        BoonData data = data(player);
        for (Boon boon : BoonPool.all()) {
            for (int i = 0; i < boon.attributes().size(); i++) {
                Boon.AttributeBonus bonus = boon.attributes().get(i);
                AttributeInstance instance = player.getAttribute(bonus.attribute());
                if (instance == null) continue;
                ResourceLocation modifierId = RoguelikeBoons.id("boon/" + boon.id().getNamespace() + "/" + boon.id().getPath() + "/" + i);
                instance.removeModifier(modifierId);
                int level = data.level(boon.id());
                if (level > 0) {
                    instance.addPermanentModifier(new AttributeModifier(modifierId, bonus.amount() * level, bonus.operation()));
                }
            }
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyAttributes(player);
            sync(player);
        }
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyAttributes(player);
            if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
            sync(player);
        }
    }

    /** Carries the boons over to the respawned player, less one random perk level for a death. */
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BoonData data = event.getOriginal().getData(DATA).copy();
        if (event.isWasDeath()) data.bloodMark = false; // died during the blood moon: no reward for it
        if (event.isWasDeath() && !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)
                && data.level(UndyingSoul.BOON) <= 0) { // Undying Soul: no perk is lost
            for (int i = BoonConfig.levelsLostOnDeath(); i > 0; i--) {
                loseRandomLevel(player, data);
            }
        }
        player.setData(DATA, data);
    }

    private static void loseRandomLevel(ServerPlayer player, BoonData data) {
        List<ResourceLocation> tickets = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> entry : data.levels().entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) tickets.add(entry.getKey());
        }
        if (tickets.isEmpty()) return;
        ResourceLocation lost = tickets.get(player.getRandom().nextInt(tickets.size()));
        int level = data.level(lost) - 1;
        data.setLevel(lost, level);
        Boon boon = BoonPool.get(lost);
        Component name = boon != null ? Component.translatable(boon.translationKey()) : Component.literal(lost.toString());
        player.sendSystemMessage(Component.translatable("message.roguelikeboons.boon.lost", name, level).withStyle(ChatFormatting.RED));
    }
}
