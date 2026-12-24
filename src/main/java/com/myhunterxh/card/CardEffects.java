package com.myhunterxh.card;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.entity.NenBeastEntity;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/** Lo que hace cada carta. Cada método es un {@link CardEffect}: si devuelve false, la carta no se gasta. */
public final class CardEffects {

    private CardEffects() {}

    /** Regreso: teletransporta al jugador al spawn del mundo (base). */
    public static boolean returnHome(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.return"), true);
        return true;
    }

    /** Segundo aire: recarga el aura del jugador al máximo (no afecta a la vida). */
    public static boolean secondWind(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap == null || !cap.isNenUnlocked()) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.locked"), true);
            return false;
        }
        cap.setCurrentAura(cap.getMaxAura());
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.second_wind"), true);
        return true;
    }

    /** Aplica un efecto de poción leve y utilitario. */
    public static boolean potion(ServerPlayer player, Holder<MobEffect> effect, int durationTicks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, durationTicks, amplifier));
        return true;
    }

    /**
     * Cartas de bestia: aplica una tanda de efectos temáticos (fuerza, resistencia, etc.) y anuncia la
     * carta con su mensaje {@code card.effect.myhunterxh.<cardId>}.
     */
    public static boolean buff(ServerPlayer player, String cardId, MobEffectInstance... effects) {
        for (MobEffectInstance e : effects) {
            player.addEffect(e);
        }
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh." + cardId), true);
        return true;
    }

    // ── Hechizos ──────────────────────────────────────────────────────────────

    private static boolean done(ServerPlayer p, String id) {
        p.displayClientMessage(Component.translatable("card.effect.myhunterxh." + id), true);
        return true;
    }

    private static boolean cannot(ServerPlayer p, String why) {
        p.displayClientMessage(Component.translatable("card.myhunterxh.cannot." + why), true);
        return false;
    }

    /** Un efecto del mod que dura un rato: se ve en pantalla, con su icono y lo que le queda. */
    public static boolean timed(ServerPlayer p, String id, Holder<MobEffect> effect) {
        p.addEffect(new MobEffectInstance(effect, NenConfig.COMMON.cardSeconds(id) * 20, 0, false, false, true));
        sound(p, "block.beacon.power_select", 1.4F);
        return done(p, id);
    }

    /** Vuelta al Santuario: solo tiene sentido dentro de la isla. */
    public static boolean sanctuary(ServerPlayer p) {
        if (!Porpora.isInside(p)) return cannot(p, "island");
        if (Trainings.isTraining(p)) return cannot(p, "busy");
        Vec3 to = Porpora.arrival(IslandSite.SANTUARIO);
        p.teleportTo(p.serverLevel(), to.x, to.y, to.z, Set.<Relative>of(), p.getYRot(), 0.0F, true);
        sound(p, "entity.enderman.teleport", 1.2F);
        return done(p, "sanctuary");
    }

    /** Bolsa sin fondo: tu cofre de Ender, estés donde estés. */
    public static boolean enderBag(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> ChestMenu.threeRows(id, inv, who.getEnderChestInventory()),
                Component.translatable("item.myhunterxh.card_ender_bag")));
        sound(p, "block.ender_chest.open", 1.0F);
        return true;
    }

    /** Taller de bolsillo: una mesa de trabajo sin mesa. */
    public static boolean workshop(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, who) ->
                new CraftingMenu(id, inv, ContainerLevelAccess.create(p.level(), p.blockPosition())) {
                    @Override public boolean stillValid(Player player) { return true; }
                }, Component.translatable("item.myhunterxh.card_workshop")));
        return true;
    }

    /** Imán: todo lo que hay tirado cerca viene a ti. */
    public static boolean magnet(ServerPlayer p) {
        List<ItemEntity> loose = p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                p.getBoundingBox().inflate(NenConfig.COMMON.cardMagnetRadius.get()));
        if (loose.isEmpty()) return cannot(p, "nothing");
        for (ItemEntity item : loose) {
            p.serverLevel().sendParticles(ParticleTypes.ENCHANT, item.getX(), item.getY() + 0.3, item.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
            item.setPos(p.getX(), p.getY() + 0.3, p.getZ());
            item.setNoPickUpDelay();
        }
        sound(p, "block.amethyst_block.resonate", 1.0F);
        return done(p, "magnet");
    }

    /** Banquete: comida para ti y para quien esté cerca. */
    public static boolean feast(ServerPlayer p) {
        for (Player who : p.serverLevel().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8.0))) {
            who.getFoodData().eat(20, 1.0F);
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.2, who.getZ(), 12, 0.4, 0.5, 0.4, 0);
        }
        sound(p, "entity.player.burp", 1.0F);
        return done(p, "feast");
    }

    /** Purga: fuera todo lo malo que tengas encima. */
    public static boolean cleanse(ServerPlayer p) {
        if (!purge(p) && !p.isOnFire()) return cannot(p, "clean");
        p.clearFire();
        spawnAura(p, ParticleTypes.SPLASH, 40);
        sound(p, "entity.generic.splash", 1.4F);
        return done(p, "cleanse");
    }

    private static boolean purge(ServerPlayer p) {
        boolean any = false;
        for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) {
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) any |= p.removeEffect(e.getEffect());
        }
        return any;
    }

    /** Manos de herrero: arregla parte de lo que llevas puesto y en las manos. */
    public static boolean repair(ServerPlayer p) {
        boolean any = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = p.getItemBySlot(slot);
            if (!stack.isDamaged()) continue;
            stack.setDamageValue(Math.max(0, stack.getDamageValue()
                    - (int) Math.ceil(stack.getMaxDamage() * NenConfig.COMMON.cardRepair.get())));
            any = true;
        }
        if (!any) return cannot(p, "intact");
        spawnAura(p, ParticleTypes.CRIT, 30);
        sound(p, "block.anvil.use", 1.2F);
        return done(p, "repair");
    }

    /** Mirada de cazador: todo lo vivo que hay cerca brilla a través de las paredes. */
    public static boolean insight(ServerPlayer p) {
        int seen = 0;
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(NenConfig.COMMON.cardInsightRadius.get()))) {
            if (e == p) continue;
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, NenConfig.COMMON.cardSeconds("insight") * 20, 0, false, false));
            seen++;
        }
        if (seen == 0) return cannot(p, "nothing");
        sound(p, "block.beacon.activate", 1.6F);
        p.displayClientMessage(Component.translatable("card.effect.myhunterxh.insight", seen), true);
        return true;
    }

    /** Aliento del Arcángel: la vida entera, y limpio. */
    public static boolean breath(ServerPlayer p) {
        if (p.getHealth() >= p.getMaxHealth() && p.getActiveEffects().stream()
                .noneMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)) return cannot(p, "healthy");
        purge(p);
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        spawnAura(p, ParticleTypes.END_ROD, 60);
        sound(p, "block.bell.resonate", 1.6F);
        return done(p, "breath");
    }

    // ── Bestias que vienen ────────────────────────────────────────────────────

    /** Tres soldados de humo que distraen y pegan. */
    public static boolean smokeSquad(ServerPlayer p) {
        for (int i = -1; i <= 1; i++) {
            SmokeSoldierEntity soldier = ModEntities.SMOKE_SOLDIER.get().create(p.serverLevel(), EntitySpawnReason.MOB_SUMMONED);
            if (soldier == null) return false;
            Vec3 at = beside(p, i * 1.6, 1.8);
            soldier.moveTo(at.x, at.y, at.z, p.getYRot(), 0.0F);
            soldier.setColor(0x9AA0B4);
            p.serverLevel().addFreshEntity(soldier);
            p.serverLevel().sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.02);
        }
        sound(p, "entity.illusioner.mirror_move", 0.8F);
        return done(p, "beast_smoke");
    }

    /** La bestia de Nen, prestada un rato: pelea contigo y no gasta aura. */
    public static boolean guardian(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.isNenUnlocked()) return cannot(p, "nen");
        NenBeastEntity beast = ModEntities.NEN_BEAST.get().create(p.serverLevel(), EntitySpawnReason.MOB_SUMMONED);
        if (beast == null) return false;
        Vec3 at = beside(p, 0, 2.0);
        beast.moveTo(at.x, at.y, at.z, p.getYRot(), 0.0F);
        beast.initFromOwner(p, cap.getHunterLevel(), cap.getNenType());
        beast.lendFor(NenConfig.COMMON.cardSeconds("beast_guardian") * 20);
        p.serverLevel().addFreshEntity(beast);
        sound(p, "entity.ravager.roar", 1.4F);
        return done(p, "beast_guardian");
    }

    /** Un sitio delante del jugador donde quepa algo; si no, donde está. */
    private static Vec3 beside(ServerPlayer p, double side, double ahead) {
        Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot());
        Vec3 at = p.position().add(look.scale(ahead)).add(look.yRot((float) (Math.PI / 2)).scale(side));
        return p.serverLevel().noCollision(p.getBoundingBox().move(at.subtract(p.position()))) ? at : p.position();
    }

    // ── De adorno ─────────────────────────────────────────────────────────────

    /** Fuegos de Naipe: tres cohetes que no hacen daño. */
    public static boolean fireworks(ServerPlayer p) {
        int[] colors = {0xFF5470, 0x5CD0FF, 0xFFD84A};
        for (int i = 0; i < 3; i++) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(
                    i == 2 ? FireworkExplosion.Shape.STAR : FireworkExplosion.Shape.LARGE_BALL,
                    IntList.of(colors[i]), IntList.of(0xFFFFFF), true, i == 1))));
            Vec3 at = beside(p, (i - 1) * 2.0, 3.0);
            p.serverLevel().addFreshEntity(new FireworkRocketEntity(p.serverLevel(), at.x, at.y + 0.5, at.z, rocket));
        }
        return done(p, "cosmetic_fireworks");
    }

    private static void sound(ServerPlayer p, String id, float pitch) {
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.vanilla(id), SoundSource.PLAYERS, 0.8F, pitch);
    }

    /** Cosmético: baña al jugador en destellos (partículas end_rod), sin efecto jugable. */
    public static boolean sparkle(ServerPlayer player) {
        spawnAura(player, net.minecraft.core.particles.ParticleTypes.END_ROD, 40);
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.cosmetic_sparkle"), true);
        return true;
    }

    /** Cosmético: fulgor dorado (partículas de tótem) + un breve resplandor visible (Glowing). */
    public static boolean radiance(ServerPlayer player) {
        spawnAura(player, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 60);
        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 1200, 0));
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.cosmetic_radiance"), true);
        return true;
    }

    private static void spawnAura(ServerPlayer player, net.minecraft.core.particles.ParticleOptions particle, int count) {
        player.serverLevel().sendParticles(particle,
                player.getX(), player.getY() + 1.0, player.getZ(), count, 0.5, 1.0, 0.5, 0.03);
    }
}
