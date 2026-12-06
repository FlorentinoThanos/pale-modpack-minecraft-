package com.example.thepale.boons;

import com.example.thepale.AnchorKeepsInventory;
import com.example.thepale.ThePale;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Deep Pockets boon: up to three more rows of nine slots under the player's inventory (the E screen). The slots are
 * added at the end of the inventory menu, so no slot of the vanilla inventory changes its number. What the main
 * inventory can't take when picking up goes there; on death it drops like the rest of the inventory.
 */
public final class Pocket {
    public static final int ROWS = 3;
    public static final int SIZE = ROWS * 9;
    public static final ResourceLocation BOON = ThePale.id("deep_pockets");
    /** The rows the client's own player has; sent by the server. */
    public static volatile int clientRows;

    private Pocket() {}

    /** {@return how many rows the player has} */
    public static int rows(Player player) {
        if (player.level().isClientSide()) return Math.min(clientRows, ROWS);
        return Math.min(Boons.data(player).level(BOON), ROWS);
    }

    public static Items items(Player player) {
        return player.getData(Boons.POCKET);
    }

    /** The stored items, kept with the player. */
    public static final class Items implements Container, INBTSerializable<CompoundTag> {
        private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);

        @Override public int getContainerSize() { return SIZE; }
        @Override public boolean isEmpty() { return stacks.stream().allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getItem(int slot) { return stacks.get(slot); }
        @Override public ItemStack removeItem(int slot, int amount) { return ContainerHelper.removeItem(stacks, slot, amount); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(stacks, slot); }
        @Override public void setItem(int slot, ItemStack stack) { stacks.set(slot, stack); }
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { stacks.replaceAll(stack -> ItemStack.EMPTY); }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            return ContainerHelper.saveAllItems(new CompoundTag(), stacks, provider);
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            clearContent();
            ContainerHelper.loadAllItems(tag, stacks, provider);
        }

        /** Puts as much of {@code stack} as fits into the first {@code slots} slots; {@code stack} shrinks by that. */
        void insert(ItemStack stack, int slots) {
            for (int i = 0; i < slots && !stack.isEmpty(); i++) {
                ItemStack here = stacks.get(i);
                if (!here.isEmpty() && ItemStack.isSameItemSameComponents(here, stack)) {
                    int move = Math.min(stack.getCount(), here.getMaxStackSize() - here.getCount());
                    if (move > 0) {
                        here.grow(move);
                        stack.shrink(move);
                    }
                }
            }
            for (int i = 0; i < slots && !stack.isEmpty(); i++) {
                if (stacks.get(i).isEmpty()) {
                    stacks.set(i, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
                }
            }
        }
    }

    /**
     * The pocket as the menu sees it: looks the items up on the player each time, because loading the player (or
     * respawning) replaces the attachment after the inventory menu was built.
     */
    public static final class View implements Container {
        private final Player player;

        public View(Player player) {
            this.player = player;
        }

        private Items items() { return Pocket.items(player); }
        @Override public int getContainerSize() { return SIZE; }
        @Override public boolean isEmpty() { return items().isEmpty(); }
        @Override public ItemStack getItem(int slot) { return items().getItem(slot); }
        @Override public ItemStack removeItem(int slot, int amount) { return items().removeItem(slot, amount); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return items().removeItemNoUpdate(slot); }
        @Override public void setItem(int slot, ItemStack stack) { items().setItem(slot, stack); }
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { items().clearContent(); }
    }

    /** A pocket slot in the inventory menu; switched off past the player's rows and in creative mode. */
    public static final class PocketSlot extends Slot {
        private final Player player;

        public PocketSlot(Player player, Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.player = player;
        }

        @Override
        public boolean isActive() {
            return !player.getAbilities().instabuild && getContainerSlot() < rows(player) * 9;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return isActive();
        }
    }

    /** When the main inventory is full, a picked-up item goes into the pocket. */
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        ItemEntity entity = event.getItemEntity();
        int rows = rows(player);
        if (rows <= 0 || player.level().isClientSide() || entity.hasPickUpDelay()) return;
        ItemStack stack = entity.getItem();
        if (stack.isEmpty() || player.getInventory().getSlotWithRemainingSpace(stack) != -1 || player.getInventory().getFreeSlot() != -1) return;
        int before = stack.getCount();
        ItemStack rest = stack.copy();
        items(player).insert(rest, rows * 9);
        if (rest.getCount() == before) return;
        player.take(entity, before - rest.getCount());
        player.containerMenu.broadcastChanges();
        if (rest.isEmpty()) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        } else {
            entity.setItem(rest);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.2F, (player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 1.4F + 2.0F);
    }

    /** {@return whether the pocket stays with the player through this death} */
    private static boolean kept(Player player) {
        return player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)
                || player.getPersistentData().contains(AnchorKeepsInventory.KEY);
    }

    /** The pocket drops with the inventory (early, so grave mods such as Corpse take it too). */
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || kept(player)) return;
        Items items = items(player);
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = items.removeItemNoUpdate(i);
            if (stack.isEmpty()) continue;
            ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), stack);
            entity.setPickUpDelay(40);
            float speed = player.getRandom().nextFloat() * 0.5F;
            float angle = player.getRandom().nextFloat() * (float) (Math.PI * 2);
            entity.setDeltaMovement(-Math.sin(angle) * speed, 0.2, Math.cos(angle) * speed);
            event.getDrops().add(entity);
        }
    }

    /** Carries what is left in the pocket over to the respawned player (all of it unless it dropped). */
    public static void onClone(PlayerEvent.Clone event) {
        Items from = items(event.getOriginal());
        Items to = items(event.getEntity());
        for (int i = 0; i < SIZE; i++) {
            to.setItem(i, from.getItem(i).copy());
        }
    }

    /** Items in rows the player no longer has go back into the inventory, or drop. */
    public static void spill(ServerPlayer player) {
        Items items = items(player);
        for (int i = rows(player) * 9; i < SIZE; i++) {
            ItemStack stack = items.removeItemNoUpdate(i);
            if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
        }
    }
}
