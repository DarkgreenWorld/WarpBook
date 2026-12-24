package com.panicnot42.warp_book.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FireBlock.class)
public interface MixinFireBlock
{
    @Invoker("setFlammable")
    void warp_book$setFlammable(Block block, int igniteOdds, int burnOdds);
}
