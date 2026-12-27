package org.liziyowo.mineclash.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.unit.ClashUnit;

public class WildShard extends Item {
    public WildShard(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand usedHand) {
        ClashUnit evolvable = ClashUnit.of(target);
        if (evolvable != null){
            if (!player.level().isClientSide) {
                // 不可觉醒的生物不接受觉醒碎片
                if (!evolvable.evolvable() || evolvable.evolved()){
                    return InteractionResult.FAIL;
                }
                evolvable.setEvolved(true);
                target.level().broadcastEntityEvent(target, (byte)60);
                target.playSound(CRSoundEvents.GET_EVOLVED.get(), 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return InteractionResult.PASS;
    }
}
