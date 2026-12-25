package com.myhunterxh.items;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Pistola de Nen conjurada por la tecnica Mau del Conjurador. Tiene exactamente 5 balas
 * imbuidas en aura; al gastarlas se elimina del inventario. Las balas son hitscan:
 * atraviesan entidades (dañan a todas en la linea) pero no bloques, y dejan una pequena
 * explosion de particulas de aura en el punto de impacto.
 */
public class ConjuredNenPistolItem extends Item {

    private static final String TAG_AMMO = "NenAmmo";
    public static final int MAX_AMMO = 5;
    private static final double RANGE = 32.0;
    private static final float BULLET_DAMAGE = 5.0F; // balanceado con las tecnicas Mau

    public ConjuredNenPistolItem(Properties properties) {
        super(properties);
    }

    /** Crea una pistola con la carga completa de balas. */
    public static ItemStack createLoaded() {
        ItemStack stack = new ItemStack(com.myhunterxh.common.registry.ModItems.NEN_PISTOL.get());
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_AMMO, MAX_AMMO);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static int ammo(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt(TAG_AMMO);
    }

    private static void setAmmo(ItemStack stack, int ammo) {
        CompoundTag tag = stack.has(DataComponents.CUSTOM_DATA)
                ? stack.get(DataComponents.CUSTOM_DATA).copyTag() : new CompoundTag();
        tag.putInt(TAG_AMMO, ammo);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        int remaining = ammo(stack);
        if (remaining <= 0) {
            stack.shrink(1);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        ServerLevel server = sp.serverLevel();
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));

        // La bala se detiene en el primer bloque solido.
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        Vec3 stop = blockHit.getType() == BlockHitResult.Type.MISS ? end : blockHit.getLocation();
        double stopDist = eye.distanceTo(stop);

        // Atraviesa entidades: daña a todas las que cruce la linea hasta el bloque.
        AABB box = new AABB(eye, stop).inflate(0.3);
        for (Entity e : level.getEntities(sp, box, x -> x instanceof LivingEntity && x.isAlive())) {
            if (e.getBoundingBox().inflate(0.3).clip(eye, end)
                    .filter(hit -> eye.distanceTo(hit) <= stopDist + 0.5).isPresent()) {
                e.hurt(sp.damageSources().playerAttack(sp), BULLET_DAMAGE);
            }
        }

        // Estela + explosion de aura en el impacto.
        for (double d = 1.0; d < stopDist; d += 1.0) {
            Vec3 t = eye.add(look.scale(d));
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    t.x, t.y, t.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLASH,
                stop.x, stop.y, stop.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, sp.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.blaze.shoot"),
                SoundSource.PLAYERS, 0.8F, 1.6F);

        remaining--;
        if (remaining <= 0) {
            stack.shrink(1);
            sp.displayClientMessage(Component.translatable("item.myhunterxh.nen_pistol.gone"), true);
        } else {
            setAmmo(stack, remaining);
            sp.displayClientMessage(Component.translatable("item.myhunterxh.nen_pistol.left", remaining, MAX_AMMO), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.nen_pistol.ammo", ammo(stack), MAX_AMMO));
    }
}
