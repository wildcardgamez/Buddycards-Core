package com.wildcard.buddycards.item.component;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class BulkBoxContents {
    public static final int MAX_SIZE = 512;
    public static final BulkBoxContents EMPTY = new BulkBoxContents(List.of());
    public static final Codec<BulkBoxContents> CODEC;
    public static final StreamCodec<RegistryFriendlyByteBuf, BulkBoxContents> STREAM_CODEC;
    final List<ItemStack> items;

    public BulkBoxContents(List<ItemStack> items) {
        this.items = items;
    }

    public Iterable<ItemStack> items() {
        return this.items;
    }

    public Iterable<ItemStack> itemsCopy() {
        return Lists.transform(this.items, ItemStack::copy);
    }

    public boolean isFull() {
        return cardAmt() >= MAX_SIZE;
    }

    public int cardAmt() {
        int amt = 0;
        for (ItemStack stack : items) {
            amt += stack.getCount();
        }
        return amt;
    }

    public int size() {
        return this.items.size();
    }

    public boolean isEmpty() {
        return this.items.isEmpty();
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        } else {
            if (other instanceof BulkBoxContents) {
                return ItemStack.listMatches(this.items, ((BulkBoxContents)other).items);
            } else
                return false;
        }
    }

    public int hashCode() {
        return ItemStack.hashStackList(this.items);
    }

    static {
        CODEC = ItemStack.CODEC.listOf().xmap(BulkBoxContents::new, (contents) -> contents.items);
        STREAM_CODEC = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).map(BulkBoxContents::new, (contents) -> contents.items);
    }

    public static class Mutable {
        private final List<ItemStack> items;

        public Mutable(BulkBoxContents contents) {
            this.items = new ArrayList(contents.items);
        }

        public BulkBoxContents.Mutable clearItems() {
            this.items.clear();
            return this;
        }

        private int findStackIndex(ItemStack stack) {
            if (!stack.isStackable()) {
                return -1;
            } else {
                for(int i = 0; i < this.items.size(); ++i) {
                    if (ItemStack.isSameItemSameComponents(this.items.get(i), stack)) {
                        return i;
                    }
                }
                return -1;
            }
        }

        private int getMaxAmountToAdd() {
            int amt = 0;
            for (ItemStack stack : items) {
                amt += stack.getCount();
            }
            return MAX_SIZE - amt;
        }

        public int tryInsert(ItemStack stack) {
            if (!stack.isEmpty() && stack.canFitInsideContainerItems()) {
                int size = Math.min(stack.getCount(), this.getMaxAmountToAdd());
                if (size == 0)
                    return 0;
                int j = this.findStackIndex(stack);
                if (j != -1) {
                    ItemStack itemstack = this.items.remove(j);
                    int amt = itemstack.getCount() + size;
                    while (amt > 0) {
                        int stackSize = Math.min(amt, 64);
                        ItemStack splitStack = itemstack.copyWithCount(stackSize);
                        stack.shrink(size);
                        this.items.addFirst(splitStack);
                        amt -= stackSize;
                    }
                } else
                    this.items.addFirst(stack.split(size));
                return size;
            } else {
                return 0;
            }
        }

        public int tryTransfer(Slot slot, Player player) {
            return this.tryInsert(slot.safeTake(slot.getItem().getCount(), getMaxAmountToAdd(), player));
        }

        @Nullable
        public ItemStack removeOne() {
            if (!this.items.isEmpty())
                return this.items.removeFirst().copy();
            return null;
        }

        public BulkBoxContents toImmutable() {
            return new BulkBoxContents(List.copyOf(this.items));
        }
    }
}
