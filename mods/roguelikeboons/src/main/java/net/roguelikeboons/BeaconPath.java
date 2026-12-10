package net.roguelikeboons;

import net.roguelikeboons.RoguelikeBoons;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Beacon Path boon (legendary): stand on a lit beacon and sneak to see the beacons you have opened; pick one to go
 * there, if it is lit too (any dimension). Lit: the pyramid is built and the beam is on. Five minutes between two trips.
 */
public final class BeaconPath {
    public static final ResourceLocation BOON = RoguelikeBoons.id("beacon_path");
    private static final long COOLDOWN = 20L * 60 * 5;
    private static final int MAX_KNOWN = 32;
    private static final Set<UUID> sneaking = new HashSet<>();

    private BeaconPath() {}

    /** A right click on a beacon (which opens it) remembers it. */
    public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.isCanceled()) return;
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof BeaconBlockEntity beacon) remember(event.getEntity(), beacon);
    }

    /** Called when a player opens a beacon: it is remembered for them (whether or not they have the boon yet). */
    public static void remember(Player player, BeaconBlockEntity beacon) {
        if (!(player instanceof ServerPlayer serverPlayer) || beacon.getLevel() == null) return;
        BoonData data = Boons.data(serverPlayer);
        GlobalPos pos = GlobalPos.of(beacon.getLevel().dimension(), beacon.getBlockPos());
        String name = beacon.getCustomName() != null ? beacon.getCustomName().getString() : "";
        data.beacons.removeIf(known -> known.pos().equals(pos));
        data.beacons.add(0, new BoonData.KnownBeacon(pos, name));
        while (data.beacons.size() > MAX_KNOWN) data.beacons.removeLast();
    }

    static boolean lit(ServerLevel level, BlockPos pos) {
        // getBeamSections() is empty while the beacon has no pyramid (levels == 0), so a non-empty list means it works.
        return level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon && !beacon.getBeamSections().isEmpty();
    }

    /** {@return the lit beacon the player stands on, or null} */
    static BlockPos standingOn(ServerPlayer player) {
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        return lit(player.serverLevel(), below) ? below : null;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean down = player.isShiftKeyDown();
        boolean was = down ? !sneaking.add(player.getUUID()) : !sneaking.remove(player.getUUID());
        if (!down || was || Boons.data(player).level(BOON) <= 0) return;
        BlockPos here = standingOn(player);
        if (here == null) return;
        BoonData data = Boons.data(player);
        GlobalPos from = GlobalPos.of(player.level().dimension(), here);
        List<BoonPayloads.BeaconEntry> entries = new ArrayList<>();
        for (int i = 0; i < data.beacons.size(); i++) {
            BoonData.KnownBeacon known = data.beacons.get(i);
            if (known.pos().equals(from)) continue;
            BlockPos pos = known.pos().pos();
            entries.add(new BoonPayloads.BeaconEntry(i, known.name(), known.pos().dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ()));
        }
        long wait = Math.max(0, data.beaconPathReady - player.serverLevel().getGameTime());
        PacketDistributor.sendToPlayer(player, new BoonPayloads.BeaconList(entries, (int) (wait / 20)));
    }

    /** The player picked beacon number {@code index} of their list. */
    public static void travel(ServerPlayer player, int index) {
        BoonData data = Boons.data(player);
        if (data.level(BOON) <= 0 || index < 0 || index >= data.beacons.size()) return;
        BlockPos here = standingOn(player);
        if (here == null) {
            player.displayClientMessage(Component.translatable("message.roguelikeboons.beacon_path.stand").withStyle(ChatFormatting.RED), true);
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < data.beaconPathReady) {
            player.displayClientMessage(Component.translatable("message.roguelikeboons.beacon_path.cooldown", (data.beaconPathReady - now) / 20 + 1)
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        BoonData.KnownBeacon target = data.beacons.get(index);
        ServerLevel level = player.server.getLevel(target.pos().dimension());
        BlockPos pos = target.pos().pos();
        if (level == null) return;
        level.getChunk(pos); // loads it
        if (!(level.getBlockEntity(pos) instanceof BeaconBlockEntity)) {
            data.beacons.remove(index);
            player.displayClientMessage(Component.translatable("message.roguelikeboons.beacon_path.gone").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!lit(level, pos)) {
            player.displayClientMessage(Component.translatable("message.roguelikeboons.beacon_path.dark").withStyle(ChatFormatting.RED), true);
            return;
        }
        data.beaconPathReady = now + COOLDOWN;
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.teleportTo(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        level.playSound(null, pos.above(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }
}
