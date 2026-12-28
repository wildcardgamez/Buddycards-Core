package com.wildcard.buddycards.item;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.wildcard.buddycards.registries.BuddycardsComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.math.Fraction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class BulkboxItem extends Item {
    private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);
    private static final int MAX_WEIGHT = 1024;
    
    public BulkboxItem(Properties properties) {
        super(properties);
    }
    public static float getFullnessDisplay(ItemStack stack) {
        BulkboxContents bulkboxcontents = stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
        return (float) bulkboxcontents.cardAmt() / MAX_WEIGHT;
    }

    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (stack.getCount() == 1 && action == ClickAction.SECONDARY) {
            BulkboxContents bulkboxcontents = stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
            ItemStack itemstack = slot.getItem();
            BulkboxContents.Mutable bulkboxcontents$mutable = new BulkboxContents.Mutable(bulkboxcontents);
            if (itemstack.isEmpty()) {
                this.playRemoveOneSound(player);
                ItemStack itemstack1 = bulkboxcontents$mutable.removeOne();
                if (itemstack1 != null) {
                    ItemStack itemstack2 = slot.safeInsert(itemstack1);
                    bulkboxcontents$mutable.tryInsert(itemstack2);
                }
            } else if (itemstack.getItem() instanceof BuddycardItem && itemstack.canFitInsideContainerItems()) {
                int i = bulkboxcontents$mutable.tryTransfer(slot, player);
                if (i > 0) {
                    this.playInsertSound(player);
                }
            }

            stack.set(BuddycardsComponents.BULKBOX_CONTENTS, bulkboxcontents$mutable.toImmutable());
            return true;
        } else {
            return false;
        }
    }

    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (stack.getCount() != 1) {
            return false;
        } else if (action == ClickAction.SECONDARY && slot.allowModification(player)) {
            BulkboxContents bulkboxcontents = stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
            if (bulkboxcontents == null) {
                return false;
            } else {
                BulkboxContents.Mutable bulkboxcontents$mutable = new BulkboxContents.Mutable(bulkboxcontents);
                if (other.isEmpty()) {
                    ItemStack itemstack = bulkboxcontents$mutable.removeOne();
                    if (itemstack != null) {
                        this.playRemoveOneSound(player);
                        access.set(itemstack);
                    }
                } else if (other.getItem() instanceof BuddycardItem) {
                    int i = bulkboxcontents$mutable.tryInsert(other);
                    if (i > 0) {
                        this.playInsertSound(player);
                    }
                }

                stack.set(BuddycardsComponents.BULKBOX_CONTENTS, bulkboxcontents$mutable.toImmutable());
                return true;
            }
        } else {
            return false;
        }
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack itemstack = player.getItemInHand(usedHand);
        if (dropContents(itemstack, player)) {
            this.playDropContentsSound(player);
            player.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
        } else {
            return InteractionResultHolder.fail(itemstack);
        }
    }

    public boolean isBarVisible(ItemStack stack) {
        BulkboxContents bulkboxcontents = (BulkboxContents)stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
        return !bulkboxcontents.items.isEmpty();
    }

    public int getBarWidth(ItemStack stack) {
        BulkboxContents bulkboxcontents = (BulkboxContents)stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
        return Math.min(1 + (int)((float)bulkboxcontents.cardAmt() / MAX_WEIGHT * 12), 13);
    }

    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    private static boolean dropContents(ItemStack stack, Player player) {
        BulkboxContents bulkboxcontents = (BulkboxContents)stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (bulkboxcontents != null && !bulkboxcontents.isEmpty()) {
            stack.set(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
            if (player instanceof ServerPlayer) {
                bulkboxcontents.itemsCopy().forEach((p_330078_) -> player.drop(p_330078_, true));
            }

            return true;
        } else {
            return false;
        }
    }

    //public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
    //    return !stack.has(DataComponents.HIDE_TOOLTIP) && !stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP) ? Optional.ofNullable(stack.get(BuddycardsComponents.BULKBOX_CONTENTS)).map(BulkboxTooltip::new) : Optional.empty();
    //}
    
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        BulkboxContents bulkboxcontents = stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (bulkboxcontents != null) {
            tooltipComponents.add(Component.translatable("item.minecraft.bulkbox.fullness", bulkboxcontents.cardAmt(), MAX_WEIGHT).withStyle(ChatFormatting.GRAY));
        }

    }

    public void onDestroyed(ItemEntity itemEntity) {
        BulkboxContents bulkboxcontents = (BulkboxContents)itemEntity.getItem().get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (bulkboxcontents != null) {
            itemEntity.getItem().set(BuddycardsComponents.BULKBOX_CONTENTS, BulkboxContents.EMPTY);
            ItemUtils.onContainerDestroyed(itemEntity, bulkboxcontents.itemsCopy());
        }

    }

    private void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playDropContentsSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }
    
    public static final class BulkboxContents {
        public static final BulkboxContents EMPTY = new BulkboxContents(List.of());
        public static final Codec<BulkboxContents> CODEC;
        public static final StreamCodec<RegistryFriendlyByteBuf, BulkboxContents> STREAM_CODEC;
        private static final int NO_STACK_INDEX = -1;
        final List<ItemStack> items;

        BulkboxContents(List<ItemStack> items) {
            this.items = items;
        }

        public ItemStack getItemUnsafe(int index) {
            return this.items.get(index);
        }

        public Stream<ItemStack> itemCopyStream() {
            return this.items.stream().map(ItemStack::copy);
        }

        public Iterable<ItemStack> items() {
            return this.items;
        }

        public Iterable<ItemStack> itemsCopy() {
            return Lists.transform(this.items, ItemStack::copy);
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
                if (other instanceof BulkboxContents) {
                    return ItemStack.listMatches(this.items, ((BulkboxContents)other).items);
                } else
                    return false;
            }
        }

        public int hashCode() {
            return ItemStack.hashStackList(this.items);
        }

        public String toString() {
            return "BulkboxContents" + String.valueOf(this.items);
        }

        static {
            CODEC = ItemStack.CODEC.listOf().xmap(BulkboxContents::new, (contents) -> contents.items);
            STREAM_CODEC = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).map(BulkboxContents::new, (contents) -> contents.items);
        }

        public static class Mutable {
            private final List<ItemStack> items;
            private Fraction weight;

            public Mutable(BulkboxContents contents) {
                this.items = new ArrayList(contents.items);
            }

            public BulkboxContents.Mutable clearItems() {
                this.items.clear();
                this.weight = Fraction.ZERO;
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
                return MAX_WEIGHT - amt;
            }

            public int tryInsert(ItemStack stack) {
                if (!stack.isEmpty() && stack.canFitInsideContainerItems()) {
                    int i = Math.min(stack.getCount(), this.getMaxAmountToAdd());
                    if (i == 0) {
                        return 0;
                    } else {
                        int j = this.findStackIndex(stack);
                        if (j != -1) {
                            ItemStack itemstack = this.items.remove(j);
                            int amt = itemstack.getCount() + i;
                            while (amt > 0) {
                                int stackSize = Math.min(amt, 64);
                                ItemStack itemstack1 = itemstack.copyWithCount(stackSize);
                                stack.shrink(i);
                                this.items.addFirst(itemstack1);
                                amt -= stackSize;
                            }
                        } else {
                            this.items.addFirst(stack.split(i));
                        }

                        return i;
                    }
                } else {
                    return 0;
                }
            }

            public int tryTransfer(Slot slot, Player player) {
                ItemStack itemstack = slot.getItem();
                int i = this.getMaxAmountToAdd();
                return this.tryInsert(slot.safeTake(itemstack.getCount(), i, player));
            }

            @Nullable
            public ItemStack removeOne() {
                if (this.items.isEmpty()) {
                    return null;
                } else {
                    return this.items.removeFirst().copy();
                }
            }

            public BulkboxContents toImmutable() {
                return new BulkboxContents(List.copyOf(this.items));
            }
        }
    }

    public record BulkboxTooltip(BulkboxContents contents) implements TooltipComponent {
    }
}
