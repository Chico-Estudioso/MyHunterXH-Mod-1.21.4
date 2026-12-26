package com.myhunterxh.items;

import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trails;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** El Cebo de Mauro: trae cerca una presa de las que viven donde estás, y mejor si es una que te falta. */
public class BaitItem extends Item {

    private static final int REST_TICKS = 200, TRIES = 24;
    private static final List<String> DAY = List.of("chicken", "rabbit", "pig", "sheep", "cow", "armadillo", "goat", "fox", "wolf", "polar_bear");
    private static final List<String> NIGHT = List.of("zombie", "skeleton", "spider", "creeper", "husk", "stray", "bogged", "cave_spider", "enderman");
    private static final List<String> NETHER = List.of("hoglin", "wither_skeleton", "blaze", "enderman");
    private static final List<String> END = List.of("enderman");

    public BaitItem(Properties properties) { super(properties); }

    /** Lo que puede acudir ahora y aquí. */
    public static List<Prey> around(Level level) {
        boolean calm = level.getDifficulty() == Difficulty.PEACEFUL;
        List<String> ids = level.dimension() == Level.NETHER ? calm ? List.of() : NETHER
                : level.dimension() == Level.END ? calm ? List.of() : END : calm || level.isDay() ? DAY : NIGHT;
        return ids.stream().map(id -> PreyBook.byId("minecraft:" + id)).toList();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel world)) return InteractionResultHolder.success(player.getItemInHand(hand));
        Mob came = call(world, p);
        if (came == null) {
            p.displayClientMessage(Component.translatable("item.myhunterxh.beast_bait.none"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        ItemStack held = p.getItemInHand(hand);
        held.consume(1, p);
        p.getCooldowns().addCooldown(this, REST_TICKS);
        world.playSound(null, p.blockPosition(), SoundEvents.FOX_SNIFF, SoundSource.PLAYERS, 1.0F, 0.8F);
        p.displayClientMessage(Component.translatable("item.myhunterxh.beast_bait.comes", came.getType().getDescription()), true);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    /** Trae una, o null si no hay dónde. */
    public static Mob call(ServerLevel level, ServerPlayer p) {
        List<Prey> all = around(level), missing = all.stream().filter(prey -> Trails.isMissing(p, prey)).toList();
        List<Prey> from = missing.isEmpty() ? all : missing;
        if (from.isEmpty()) return null;
        RandomSource random = p.getRandom();
        Prey prey = from.get(random.nextInt(from.size()));
        for (int i = 0; i < TRIES; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 10 + random.nextDouble() * 6;
            BlockPos at = floor(level, prey, BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r));
            if (at == null) continue;
            Entity e = prey.type().spawn(level, at, MobSpawnType.MOB_SUMMONED);
            if (!(e instanceof Mob mob)) continue;
            mob.getLookControl().setLookAt(p);
            return mob;
        }
        return null;
    }

    /** Suelo firme y con sitio cerca de esa altura, o null. */
    private static BlockPos floor(ServerLevel level, Prey prey, BlockPos near) {
        if (!level.isLoaded(near)) return null;
        for (int d = 0; d <= 16; d++) {
            BlockPos at = near.above(d % 2 == 0 ? d / 2 : -(d + 1) / 2);
            if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && level.getFluidState(at).isEmpty()
                    && level.noCollision(prey.type().getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) return at;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.beast_bait.desc").withStyle(ChatFormatting.GRAY));
    }
}
