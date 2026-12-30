package com.wildcard.buddycards.item;

import com.wildcard.buddycards.item.component.BulkBoxContents;
import com.wildcard.buddycards.registries.BuddycardsComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.List;

public class BulkBoxItem extends Item {
    private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);

    public BulkBoxItem(Properties properties) {
        super(properties);
    }

    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (stack.getCount() == 1 && action == ClickAction.SECONDARY) {
            BulkBoxContents BulkBoxContents = stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, new BulkBoxContents(List.of()));
            ItemStack itemstack = slot.getItem();
            BulkBoxContents.Mutable BulkBoxContents$mutable = new BulkBoxContents.Mutable(BulkBoxContents);
            if (itemstack.isEmpty()) {
                this.playRemoveOneSound(player);
                ItemStack itemstack1 = BulkBoxContents$mutable.removeOne();
                if (itemstack1 != null) {
                    ItemStack itemstack2 = slot.safeInsert(itemstack1);
                    BulkBoxContents$mutable.tryInsert(itemstack2);
                }
            } else if (itemstack.getItem() instanceof BuddycardItem && itemstack.canFitInsideContainerItems()) {
                int i = BulkBoxContents$mutable.tryTransfer(slot, player);
                if (i > 0) {
                    this.playInsertSound(player);
                }
            }

            stack.set(BuddycardsComponents.BULKBOX_CONTENTS, BulkBoxContents$mutable.toImmutable());
            return true;
        } else {
            return false;
        }
    }

    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (stack.getCount() != 1) {
            return false;
        } else if (action == ClickAction.SECONDARY && slot.allowModification(player)) {
            BulkBoxContents BulkBoxContents = stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
            if (BulkBoxContents == null) {
                return false;
            } else {
                BulkBoxContents.Mutable BulkBoxContents$mutable = new BulkBoxContents.Mutable(BulkBoxContents);
                if (other.isEmpty()) {
                    ItemStack itemstack = BulkBoxContents$mutable.removeOne();
                    if (itemstack != null) {
                        this.playRemoveOneSound(player);
                        access.set(itemstack);
                    }
                } else if (other.getItem() instanceof BuddycardItem) {
                    int i = BulkBoxContents$mutable.tryInsert(other);
                    if (i > 0) {
                        this.playInsertSound(player);
                    }
                }

                stack.set(BuddycardsComponents.BULKBOX_CONTENTS, BulkBoxContents$mutable.toImmutable());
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
        BulkBoxContents contents = stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, new BulkBoxContents(List.of()));
        return contents.cardAmt() > 0;
    }

    public int getBarWidth(ItemStack stack) {
        BulkBoxContents contents = stack.getOrDefault(BuddycardsComponents.BULKBOX_CONTENTS, new BulkBoxContents(List.of()));
        return Math.min(1 + (int)((float)contents.cardAmt() / BulkBoxContents.MAX_SIZE * 12), 13);
    }

    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    private static boolean dropContents(ItemStack stack, Player player) {
        BulkBoxContents contents = stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (contents != null && !contents.isEmpty()) {
            stack.set(BuddycardsComponents.BULKBOX_CONTENTS, new BulkBoxContents(List.of()));
            if (player instanceof ServerPlayer) {
                contents.itemsCopy().forEach((i) -> player.drop(i, true));
            }

            return true;
        } else {
            return false;
        }
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        if (stack.has(DataComponents.DYED_COLOR))
            tooltipComponents.add(Component.translatable("item.dyed").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        BulkBoxContents contents = stack.get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (contents != null) {
            tooltipComponents.add(Component.translatable("item.buddycards.bulk_box.fullness", contents.cardAmt(), BulkBoxContents.MAX_SIZE).withStyle(ChatFormatting.GRAY));
        }
    }

    public void onDestroyed(ItemEntity itemEntity) {
        BulkBoxContents contents = itemEntity.getItem().get(BuddycardsComponents.BULKBOX_CONTENTS);
        if (contents != null) {
            itemEntity.getItem().set(BuddycardsComponents.BULKBOX_CONTENTS, new BulkBoxContents(List.of()));
            ItemUtils.onContainerDestroyed(itemEntity, contents.itemsCopy());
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
}
