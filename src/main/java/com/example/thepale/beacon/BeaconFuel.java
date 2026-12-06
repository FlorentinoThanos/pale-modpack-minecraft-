package com.example.thepale.beacon;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

/** The prometheum slot of a beacon, and how the beacon's menu reaches it. */
public final class BeaconFuel {
    private BeaconFuel() {}

    /** Implemented by the beacon block entity. */
    public interface Holder {
        Container thepale$fuel();

        /** {@return whole in-game hours of fuel left, the burning ingot included} */
        int thepale$hoursLeft();

        /** {@return whether the beacon is built and its beam reaches the sky} */
        boolean thepale$lit();
    }

    /** Implemented by the beacon menu. */
    public interface Menu {
        void thepale$bind(Container fuel, Holder holder);

        int thepale$hoursLeft();
    }

    /** One stack of prometheum. */
    public static class FuelContainer extends SimpleContainer {
        public FuelContainer() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return Antigravity.isFuel(stack);
        }
    }

    /** The menu's container: the client's own until the server's menu is bound to the beacon. */
    public static final class Delegate implements Container {
        public Container target = new FuelContainer();

        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return target.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return target.getItem(slot); }
        @Override public ItemStack removeItem(int slot, int amount) { return target.removeItem(slot, amount); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return target.removeItemNoUpdate(slot); }
        @Override public void setItem(int slot, ItemStack stack) { target.setItem(slot, stack); }
        @Override public void setChanged() { target.setChanged(); }
        @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return true; }
        @Override public void clearContent() { target.clearContent(); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return Antigravity.isFuel(stack); }
    }

    /** Hours left: read from the beacon on the server, received on the client. */
    public static final class Hours extends DataSlot {
        public Holder source;
        private int value;

        @Override
        public int get() {
            return source != null ? source.thepale$hoursLeft() : value;
        }

        @Override
        public void set(int value) {
            this.value = value;
        }
    }
}
