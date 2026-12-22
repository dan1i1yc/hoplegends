package ua.hoplegends;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Events {
    static final Map<UUID, Long> SHADOW = new HashMap<>();
    static final Set<UUID> SIPHON = new HashSet<>();

    static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, taken, blocked) -> {
            if (taken <= 0) return;
            if (target instanceof ServerPlayer hurt) reveal(hurt);
            if (!(source.getEntity() instanceof ServerPlayer player)
                    || source.getDirectEntity() != player || player == target) return;
            reveal(player);
            if (!player.getMainHandItem().is(HopLegends.VAMPIRE)) return;

            player.heal(taken * 0.12F);
            if (SIPHON.remove(player.getUUID())) {
                target.setHealth(Math.max(1.0F, target.getHealth() - 4.0F));
                player.heal(4.0F);
                if (target instanceof Player victim) {
                    var food = victim.getFoodData();
                    food.setFoodLevel(Math.max(0, food.getFoodLevel() - 3));
                    var mine = player.getFoodData();
                    mine.setFoodLevel(Math.min(20, mine.getFoodLevel() + 3));
                }
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
            if (!(source.getEntity() instanceof ServerPlayer player) || player == dead) return;
            if (!(dead.level() instanceof ServerLevel level)) return;
            ItemStack weapon = player.getMainHandItem();
            if (weapon.is(HopLegends.MIDAS)) {
                dead.spawnAtLocation(level, Items.GOLD_NUGGET);
                if (dead instanceof Player && player.getRandom().nextBoolean()) {
                    LegendItem.set(weapon, "bonus", Math.min(9, LegendItem.get(weapon, "bonus") + 1));
                }
            } else if (weapon.is(HopLegends.EMERALD)) {
                dead.spawnAtLocation(level, Items.EMERALD);
            }
        });
    }

    // Атака або отримана шкода знімає невидимість
    private static void reveal(ServerPlayer player) {
        Long until = SHADOW.remove(player.getUUID());
        if (until != null && player.level().getGameTime() < until) {
            player.removeEffect(MobEffects.INVISIBILITY);
            player.removeEffect(MobEffects.SPEED);
        }
    }
}
