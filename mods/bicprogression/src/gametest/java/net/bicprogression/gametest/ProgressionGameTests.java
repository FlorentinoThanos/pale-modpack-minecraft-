package net.bicprogression.gametest;

import net.bicprogression.Tiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** gradlew runGameTestServer, with Born in Chaos in run/mods. */
@GameTestHolder(ProgressionGameTests.MOD_ID)
@PrefixGameTestTemplate(false)
@Mod(ProgressionGameTests.MOD_ID)
public final class ProgressionGameTests {
    public static final String MOD_ID = "bicprogression_gametest";
    private static final String ARENA = "arena";

    private static EntityType<?> bic(String name) {
        return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("born_in_chaos_v1", name));
    }

    private static void day(GameTestHelper helper, int day) {
        helper.getLevel().setDayTime((day - 1) * 24000L + 1000L);
    }

    private static Mob spawnNatural(GameTestHelper helper, String name, BlockPos rel) {
        return (Mob) bic(name).spawn(helper.getLevel(), helper.absolutePos(rel), MobSpawnType.NATURAL);
    }

    @GameTest(template = ARENA, batch = "gate")
    public static void tiersByDay(GameTestHelper helper) {
        helper.assertTrue(Tiers.worldTier(1) == 1 && Tiers.worldTier(6) == 2 && Tiers.worldTier(19) == 3
            && Tiers.worldTier(20) == 4 && Tiers.worldTier(100) == 5, "tier days wrong");
        helper.assertTrue(Tiers.mobTier(bic("skeleton_thrasher")) == 4, "thrasher should be tier 4");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "gate")
    public static void gatesNaturalSpawns(GameTestHelper helper) {
        day(helper, 1);
        helper.assertTrue(spawnNatural(helper, "decrepit_skeleton", new BlockPos(4, 1, 4)) != null, "tier 1 mob blocked on day 1");
        helper.assertTrue(spawnNatural(helper, "skeleton_thrasher", new BlockPos(6, 1, 6)) == null, "tier 4 mob spawned on day 1");
        helper.assertTrue(spawnNatural(helper, "lord_pumpkinhead", new BlockPos(8, 1, 8)) == null, "boss spawned on day 1");
        Object egg = bic("skeleton_thrasher").spawn(helper.getLevel(), helper.absolutePos(new BlockPos(10, 1, 10)), MobSpawnType.SPAWN_EGG);
        helper.assertTrue(egg != null, "spawn egg was blocked");
        day(helper, 20);
        helper.assertTrue(spawnNatural(helper, "skeleton_thrasher", new BlockPos(12, 1, 12)) != null, "tier 4 mob blocked on day 20");
        helper.killAllEntities();
        day(helper, 1);
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "scale")
    public static void scalesWithTier(GameTestHelper helper) {
        day(helper, 1);
        Mob weak = (Mob) helper.spawn(bic("decrepit_skeleton"), new BlockPos(4, 1, 4));
        double base = weak.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        helper.assertTrue(Math.abs(weak.getMaxHealth() - base) < 0.01, "day 1 mob got a bonus");
        day(helper, 30);
        Mob strong = (Mob) helper.spawn(bic("decrepit_skeleton"), new BlockPos(8, 1, 8));
        double expected = base * 1.6;
        helper.assertTrue(Math.abs(strong.getMaxHealth() - expected) < 0.01,
            "tier 5 health " + strong.getMaxHealth() + ", expected " + expected);
        helper.assertTrue(Math.abs(strong.getHealth() - strong.getMaxHealth()) < 0.01, "not healed to max");
        helper.assertTrue(strong.getAttribute(Attributes.ARMOR).getValue()
            >= strong.getAttribute(Attributes.ARMOR).getBaseValue() + 4 - 0.01, "armor bonus missing");
        helper.killAllEntities();
        day(helper, 1);
        helper.succeed();
    }

    /** A boss shut in a cobblestone box breaks out toward a villager. */
    @GameTest(template = ARENA, batch = "break", timeoutTicks = 600)
    public static void bossBreaksWall(GameTestHelper helper) {
        day(helper, 30);
        helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, helper.getLevel().getServer());
        // A 3x3 room with cobblestone walls 3 high, the boss inside, the villager outside.
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) for (int y = 1; y <= 4; y++) {
            boolean wall = x == 2 || x == 6 || z == 2 || z == 6 || y == 4;
            if (wall) helper.setBlock(new BlockPos(x, y, z), Blocks.COBBLESTONE);
        }
        Mob boss = (Mob) helper.spawn(bic("fallen_chaos_knight"), new BlockPos(4, 1, 4));
        boss.setPersistenceRequired();
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(12, 1, 4));
        villager.setInvulnerable(true);
        helper.onEachTick(() -> {
            if (boss.isAlive()) boss.setTarget(villager);
        });
        helper.succeedWhen(() -> {
            int broken = 0;
            for (int y = 1; y <= 3; y++) if (helper.getBlockState(new BlockPos(6, y, 4)).isAir()
                || helper.getBlockState(new BlockPos(6, y, 3)).isAir() || helper.getBlockState(new BlockPos(6, y, 5)).isAir()) broken++;
            helper.assertTrue(broken > 0, "east wall still whole");
        });
    }

    /** Without mobGriefing the boss leaves blocks alone. */
    @GameTest(template = ARENA, batch = "nogrief", timeoutTicks = 300)
    public static void respectsMobGriefing(GameTestHelper helper) {
        day(helper, 30);
        helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, helper.getLevel().getServer());
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) for (int y = 1; y <= 4; y++) {
            boolean wall = x == 2 || x == 6 || z == 2 || z == 6 || y == 4;
            if (wall) helper.setBlock(new BlockPos(x, y, z), Blocks.COBBLESTONE);
        }
        Mob boss = (Mob) helper.spawn(bic("fallen_chaos_knight"), new BlockPos(4, 1, 4));
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(12, 1, 4));
        villager.setInvulnerable(true);
        helper.onEachTick(() -> {
            if (boss.isAlive()) boss.setTarget(villager);
        });
        helper.runAfterDelay(250, () -> {
            for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) for (int y = 1; y <= 4; y++) {
                boolean wall = x == 2 || x == 6 || z == 2 || z == 6 || y == 4;
                if (wall) helper.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(x, y, z));
            }
            helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, helper.getLevel().getServer());
            day(helper, 1);
            helper.succeed();
        });
    }
}
