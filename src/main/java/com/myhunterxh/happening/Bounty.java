package com.myhunterxh.happening;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.FoeGrowth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

/** Alguien con Nen y con precio por su cabeza: uno de los de siempre, de los que ya te tocan, pero más duro. */
final class Bounty extends Happening {

    private static final ResourceLocation TOUGH = MyHunterXH.id("happening_wanted");

    private @Nullable WorldNpcEntity foe;

    Bounty(ServerLevel level, BlockPos at, boolean exact, Collection<UUID> takers) { super(HappeningKind.WANTED, level, at, exact, takers); }

    @Override
    protected void appear(ServerPlayer near) {
        INenCapability cap = NenCapabilityProvider.get(near);
        foe = place(Happenings.foe(Happenings.tier(cap), level.random), Vec3.atBottomCenterOf(at));
        if (foe == null) return;
        FoeGrowth.meet(foe, near);
        toughen(foe);
        foe.setCustomName(HappeningKind.tr("wanted.name", foe.getType().getDescription()));
        foe.setCustomNameVisible(true);
    }

    static void toughen(LivingEntity foe) {
        more(foe, Attributes.MAX_HEALTH, NenConfig.COMMON.happenWantedHealth.get());
        more(foe, Attributes.ATTACK_DAMAGE, NenConfig.COMMON.happenWantedDamage.get());
        foe.setHealth(foe.getMaxHealth());
    }

    private static void more(LivingEntity foe, Holder<Attribute> attribute, double by) {
        AttributeInstance at = foe.getAttribute(attribute);
        if (at != null) at.addOrReplacePermanentModifier(new AttributeModifier(TOUGH, by - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    protected @Nullable Boolean check() { return foe == null ? Boolean.FALSE : foe.isAlive() ? null : Boolean.TRUE; }

    @Override
    protected void reward(ServerPlayer p) {
        Happenings.pay(p, NenConfig.COMMON.happenWantedPay.get(), true);
        Happenings.say(p, Talk.Word.GOOD);
    }
}
