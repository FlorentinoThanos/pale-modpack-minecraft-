package net.roguelikeboons.gametest;

import java.util.HashSet;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.roguelikeboons.Boon;
import net.roguelikeboons.BoonData;
import net.roguelikeboons.BoonPool;
import net.roguelikeboons.Boons;
import net.roguelikeboons.Pocket;
import net.roguelikeboons.RoguelikeBoons;
import net.roguelikeboons.UndyingSoul;

/** gradlew runGameTestServer */
@GameTestHolder(BoonGameTests.MOD_ID)
@PrefixGameTestTemplate(false)
@Mod(BoonGameTests.MOD_ID)
public final class BoonGameTests {
    public static final String MOD_ID = "roguelikeboons_gametest";
    private static final String ARENA = "arena";

    private static Boon boon(String name) {
        return BoonPool.get(RoguelikeBoons.id(name));
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    /** The pool is read from the data; Hardened needs Cold Sweat and the Insight book Pale Store, so they are left out here. */
    @GameTest(template = ARENA)
    public static void poolLoaded(GameTestHelper helper) {
        helper.assertTrue(BoonPool.all().size() == 23, "23 boons expected, got " + BoonPool.all().size());
        helper.assertTrue(boon("vitality") != null && boon("beacon_path") != null && boon("undying_soul") != null, "boons missing");
        helper.assertTrue(boon("hardened") == null, "hardened should need Cold Sweat");
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void offerAndChoose(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        int before = Boons.data(player).offers().size();
        helper.assertTrue(Boons.offer(player), "no offer");
        BoonData data = Boons.data(player);
        helper.assertTrue(data.offers().size() == before + 1, "offer not queued");
        List<ResourceLocation> cards = data.offers().getLast();
        helper.assertTrue(cards.size() == 3 && new HashSet<>(cards).size() == 3, "three different cards expected: " + cards);
        // Take the cards of the oldest offer until none waits.
        while (!data.offers().isEmpty()) {
            Boons.choose(player, data.offers().getFirst().getFirst());
        }
        helper.assertTrue(Boons.data(player).offers().isEmpty(), "offers left after choosing");
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void vitalityAddsHealth(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Boons.grant(player, boon("vitality"));
        Boons.grant(player, boon("vitality"));
        helper.assertTrue(Boons.data(player).level(RoguelikeBoons.id("vitality")) == 2, "level 2 expected");
        helper.assertTrue(player.getMaxHealth() == 24.0F, "24 max health expected, got " + player.getMaxHealth());
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void deathTakesOneLevel(GameTestHelper helper) {
        ServerPlayer dead = player(helper);
        Boons.grant(dead, boon("vitality"));
        Boons.grant(dead, boon("vitality"));
        ServerPlayer respawned = player(helper);
        Boons.onClone(new PlayerEvent.Clone(respawned, dead, true));
        helper.assertTrue(Boons.data(respawned).level(RoguelikeBoons.id("vitality")) == 1, "one level should be lost");

        ServerPlayer soul = player(helper);
        Boons.grant(soul, boon("vitality"));
        Boons.grant(soul, boon("undying_soul"));
        ServerPlayer soulRespawned = player(helper);
        Boons.onClone(new PlayerEvent.Clone(soulRespawned, soul, true));
        helper.assertTrue(UndyingSoul.has(soulRespawned), "undying soul lost");
        helper.assertTrue(Boons.data(soulRespawned).level(RoguelikeBoons.id("vitality")) == 1, "undying soul: nothing should be lost");
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void deepPocketsRows(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(Pocket.rows(player) == 0, "no rows expected");
        helper.assertTrue(player.inventoryMenu.slots.size() == 46 + Pocket.SIZE, "pocket slots missing: " + player.inventoryMenu.slots.size());
        Boons.grant(player, boon("deep_pockets"));
        helper.assertTrue(Pocket.rows(player) == 1, "one row expected");
        helper.succeed();
    }

    /** Day 3 of the world: both early boons (days 1 and 3) come, one every 100 ticks. */
    @GameTest(template = ARENA, batch = "early", timeoutTicks = 400)
    public static void earlyBoons(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        int before = Boons.data(player).offers().size();
        helper.getLevel().getServer().overworld().setDayTime(3 * 24000L + 1000L);
        helper.succeedWhen(() -> helper.assertTrue(Boons.data(player).offers().size() >= before + 2, "waiting for two early offers"));
    }
}
