package net.bicprogression;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Bosses that cannot reach their target break the blocks between them and it. */
public final class BlockBreaker {
    private static final int CHECK_EVERY = 10;

    private static final class State {
        Vec3 lastPos;
        int stuck;
        int cooldown;
    }

    private static final Map<Mob, State> STATES = new WeakHashMap<>();

    private BlockBreaker() {}

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        if (!ProgressionConfig.BREAK_ENABLED.get() || !Tiers.isBreaker(mob.getType())) return;
        if ((mob.tickCount + mob.getId()) % CHECK_EVERY != 0) return;

        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || target.level() != level) {
            STATES.remove(mob);
            return;
        }
        if (Tiers.worldTier(level.getServer()) < ProgressionConfig.BREAK_FROM_TIER.get()) return;
        if (!EventHooks.canEntityGrief(level, mob)) return;

        State s = STATES.computeIfAbsent(mob, m -> new State());
        Vec3 pos = mob.position();
        double reach = mob.getBbWidth() / 2.0 + target.getBbWidth() / 2.0 + 1.5;
        boolean far = mob.distanceTo(target) > reach;
        boolean notMoving = s.lastPos != null && s.lastPos.distanceToSqr(pos) < 0.04;
        Path path = mob.getNavigation().getPath();
        boolean noRoute = path == null || !path.canReach();
        s.lastPos = pos;
        s.stuck = far && (notMoving || noRoute) ? s.stuck + CHECK_EVERY : 0;
        s.cooldown -= CHECK_EVERY;
        if (s.stuck < ProgressionConfig.BREAK_STUCK_TICKS.get() || s.cooldown > 0) return;

        BlockPos pick = pickBlock(level, mob, target);
        if (pick != null) {
            level.destroyBlock(pick, ProgressionConfig.BREAK_DROPS.get(), mob);
            s.cooldown = ProgressionConfig.BREAK_INTERVAL.get();
        }
    }

    /** First the block between the boss's eyes and the target; otherwise the closest block in front of it. */
    static BlockPos pickBlock(ServerLevel level, Mob mob, LivingEntity target) {
        for (Vec3 to : new Vec3[] {target.getEyePosition(), target.position().add(0, 0.5, 0)}) {
            BlockHitResult hit = level.clip(new ClipContext(mob.getEyePosition(), to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().getCenter().distanceTo(mob.position()) < 4.0
                && canBreak(level, hit.getBlockPos())) {
                return hit.getBlockPos();
            }
        }

        Vec3 dir = target.position().subtract(mob.position());
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        AABB box = mob.getBoundingBox().move(flat.scale(0.8));
        if (dir.y > 1.5) box = box.expandTowards(0, 1.0, 0);
        if (dir.y < -1.5 && flat.lengthSqr() < 0.25) box = box.expandTowards(0, -1.0, 0);
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY + 0.01, box.minZ),
                BlockPos.containing(box.maxX - 1.0E-3, box.maxY, box.maxZ - 1.0E-3))) {
            if (canBreak(level, p)) candidates.add(p.immutable());
        }
        Vec3 aim = mob.position().add(flat).add(0, Math.signum(dir.y) * 0.5 + mob.getBbHeight() / 2.0, 0);
        return candidates.stream().min(Comparator.comparingDouble(p -> p.getCenter().distanceToSqr(aim))).orElse(null);
    }

    static boolean canBreak(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness > ProgressionConfig.BREAK_MAX_HARDNESS.get()) return false;
        if (ProgressionConfig.BREAK_PROTECT_CONTAINERS.get() && state.hasBlockEntity()) return false;
        return !blacklisted(state);
    }

    private static boolean blacklisted(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        for (String entry : ProgressionConfig.BREAK_BLACKLIST.get()) {
            String e = entry.trim();
            if (e.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(e.substring(1));
                if (tag != null && state.is(TagKey.<Block>create(Registries.BLOCK, tag))) return true;
            } else if (id.toString().equals(e)) {
                return true;
            }
        }
        return false;
    }
}
