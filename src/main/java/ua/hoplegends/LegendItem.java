package ua.hoplegends;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class LegendItem extends Item {
    public LegendItem(Properties props) {
        super(props);
    }

    static int get(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(key, 0);
    }

    static void set(ItemStack stack, String key, int value) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key, value));
    }

    // Midas та Emerald мають Sharpness, що росте
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        int sharpness = 0;
        if (this == HopLegends.MIDAS) sharpness = Math.min(10, 1 + get(stack, "bonus"));
        if (this == HopLegends.EMERALD) sharpness = Math.min(10, 1 + get(stack, "emeralds") / 8);
        if (sharpness > 0) {
            var holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.SHARPNESS);
            stack.enchant(holder, sharpness);
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean active = this == HopLegends.SHADOW || this == HopLegends.KATANA
                || this == HopLegends.VAMPIRE || (this == HopLegends.EMERALD && player.isShiftKeyDown());
        if (!active || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        if (this == HopLegends.SHADOW) {
            sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false));
            sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 2, false, false));
            Events.SHADOW.put(sp.getUUID(), server.getGameTime() + 200);
            sp.getCooldowns().addCooldown(stack, 32 * 20);
        } else if (this == HopLegends.KATANA) {
            dash(server, sp);
            sp.getCooldowns().addCooldown(stack, 12 * 20);
        } else if (this == HopLegends.VAMPIRE) {
            Events.SIPHON.add(sp.getUUID());
            sp.getCooldowns().addCooldown(stack, 30 * 20);
        } else {
            deposit(sp, stack);
        }
        return InteractionResult.SUCCESS;
    }

    // Телепорт до 12 блоків, не крізь стіни
    private static void dash(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        double max = player.pick(12, 1.0F, false).getLocation().distanceTo(player.getEyePosition());
        for (double d = max; d >= 1; d -= 0.5) {
            Vec3 move = look.scale(d);
            if (level.noCollision(player, player.getBoundingBox().move(move))) {
                Vec3 to = player.position().add(move);
                player.teleportTo(to.x, to.y, to.z);
                player.resetFallDistance();
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
        }
    }

    // Один клік кладе до 8 смарагдів
    private static void deposit(ServerPlayer player, ItemStack sword) {
        int stored = get(sword, "emeralds");
        int left = Math.min(8, 72 - stored);
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack item = inventory.getItem(i);
            if (item.is(Items.EMERALD)) {
                int taken = Math.min(left, item.getCount());
                item.shrink(taken);
                left -= taken;
                stored += taken;
            }
        }
        set(sword, "emeralds", stored);
    }
}
