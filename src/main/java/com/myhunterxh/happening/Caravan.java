package com.myhunterxh.happening;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.FoeGrowth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Asaltan a un comerciante. El asalto no empieza hasta que llegas, así que siempre estás a tiempo, y lo que aguanta se cuenta en
 * golpes: da igual lo fuertes que sean quienes le atacan.
 */
final class Caravan extends Happening {

    /** Lo que se puede alejar al huir: si echara a correr de verdad, habría que ir detrás. */
    private static final int ROOM = 9;

    private final List<WorldNpcEntity> foes = new ArrayList<>();
    private @Nullable WorldNpcEntity merchant;

    Caravan(ServerLevel level, BlockPos at, boolean exact, Collection<UUID> takers) { super(HappeningKind.CARAVAN, level, at, exact, takers); }

    @Override
    protected void appear(ServerPlayer near) {
        foes.clear();
        INenCapability cap = NenCapabilityProvider.get(near);
        Vec3 c = Vec3.atBottomCenterOf(at);
        merchant = place(ModWorldNpcs.COMERCIANTE.get(), c);
        if (merchant == null) return;
        merchant.restrictTo(at, ROOM);
        int n = NenConfig.COMMON.happenCaravanFoes.get();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            WorldNpcEntity foe = place(Happenings.foe(Math.max(0, Happenings.tier(cap) - 1), level.random), c.add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5));
            if (foe == null) continue;
            FoeGrowth.meet(foe, near);
            // Han venido a por la caravana: a por ti solo van si les pegas. Si no, al verte llegar la dejarían en paz.
            foe.targetSelector.removeAllGoals(g -> g instanceof NearestAttackableTargetGoal);
            foe.setTarget(merchant);
            foes.add(foe);
        }
    }

    @Override
    protected @Nullable Boolean check() {
        if (merchant == null || !merchant.isAlive()) return false;
        foes.removeIf(f -> !f.isAlive());
        if (!foes.isEmpty()) {
            for (WorldNpcEntity f : foes) if (f.getTarget() == null || !f.getTarget().isAlive()) f.setTarget(merchant);
            return null;
        }
        merchant.setHealth(merchant.getMaxHealth());
        return true;
    }

    /** ¿Es quien lleva esta caravana? */
    boolean isMerchant(Entity e) { return e == merchant; }

    boolean isSaved() { return isSettled() && merchant != null && merchant.isAlive(); }

    @Override
    protected int stay() { return NenConfig.COMMON.happenCaravanStay.get() * 20; }

    @Override
    protected void reward(ServerPlayer p) {
        Happenings.pay(p, 1.0, false);
        Happenings.say(p, Talk.Word.GOOD);
    }
}
