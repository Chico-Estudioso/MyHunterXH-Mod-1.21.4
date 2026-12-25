package com.myhunterxh.mentor;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Node;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Umbrella;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.EpicUnlockPacket;
import com.myhunterxh.quimera.Essences;
import com.myhunterxh.story.Tutorial;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que hace falta para aprender una técnica. Es el <b>único sitio</b> que lo dice: el servidor lo comprueba y las pantallas lo
 * enseñan con la misma lista.
 */
public final class Learning {

    /** Una cosa que se pide. {@code amount}: la cuenta que se enseña, o "" si solo es sí o no. */
    public record Need(Component what, String amount, boolean met) {
        private static Need of(Component what, int have, int want) {
            return new Need(what, Math.min(have, want) + "/" + want, have >= want);
        }
    }

    private Learning() {}

    private static Component tr(String key, Object... args) { return Component.translatable("screen.myhunterxh.tree.need." + key, args); }

    private static int gems(MentorRank rank) { return rank == MentorRank.PRINCIPIANTE ? 0 : rank == MentorRank.AVANZADO ? 2 : 3; }

    private static int fragments(MentorRank rank) { return rank == MentorRank.MAESTRO ? 1 : 0; }

    /** Todo lo que pide un nodo. La raíz viene con la rama: solo pide que el instructor la abra. */
    public static List<Need> needs(Player p, INenCapability cap, Umbrella u, Node node) {
        List<Need> out = new ArrayList<>();
        HatsuTechnique tech = HatsuRegistry.get(node.techniqueId());
        Teacher teacher = Teacher.byId(u.mentorId());
        if (tech == null || teacher == null) return out;
        if (!cap.hasUnlockedUmbrella(u.id())) out.add(new Need(tr("branch", teacher.display()), "", false));
        if (cap.getNenType().isOpposite(tech.type())) {
            out.add(Need.of(tr("opposite"), cap.getHunterLevel(), HatsuTechnique.OPPOSITE_TYPE_MIN_LEVEL));
        }
        if (node.isRoot()) return out;
        if (!cap.isHatsuTreeUnlocked()) out.add(new Need(tr("tree"), "", false));
        if (!tech.rank().canTrain(cap.getHunterRank())) out.add(new Need(tr("rank", tech.rank().getMinHunterRank().getDisplayName()), "", false));
        NenConfig cfg = NenConfig.COMMON;
        HatsuTechnique before = HatsuRegistry.get(node.parentTechniqueId());
        Component name = before == null ? Component.empty() : Component.translatable(before.nameKey());
        // Un Hatsu copiado también cuenta usos: hay que saberse la anterior de verdad.
        if (!cap.hasLearnedHatsu(node.parentTechniqueId())) out.add(new Need(tr("before", name), "", false));
        else if (needsStatue(cap, node) && Essences.carriesStatue(p, tech.type(), tech.rank())) out.add(new Need(tr("statue"), "", true));
        else out.add(Need.of(tr("uses", name), cap.getAbilityUsage(node.parentTechniqueId()), uses(node)));
        out.add(Need.of(tr("loyalty"), Bonds.points(cap, teacher), cfg.branchBond.get() * node.depth()));
        carried(out, p, ModItems.NEN_GEM.get(), gems(tech.rank()));
        carried(out, p, ModItems.STAR_FRAGMENT.get(), fragments(tech.rank()));
        out.add(Need.of(tr("aura"), (int) cap.getCurrentAura(), Math.round(tech.trainingCost())));
        return out;
    }

    private static int uses(Node node) { return NenConfig.COMMON.branchUses.get() * node.depth(); }

    /** Le faltan usos de la técnica anterior: es lo que ahorra una estatua de esencia. */
    private static boolean needsStatue(INenCapability cap, Node node) { return cap.getAbilityUsage(node.parentTechniqueId()) < uses(node); }

    private static void carried(List<Need> out, Player p, Item item, int count) {
        if (count > 0) out.add(Need.of(new ItemStack(item).getHoverName(), p.getInventory().countItem(item), count));
    }

    public static boolean ready(Player p, INenCapability cap, Umbrella u, Node node) {
        if (cap.hasLearnedHatsu(node.techniqueId())) return false;
        if (node.isRoot() && !cap.hasUnlockedUmbrella(u.id())) return false;
        return needs(p, cap, u, node).stream().allMatch(Need::met);
    }

    /** ¿Puede abrir ya la rama de este instructor? Hay que tenerlo delante. */
    public static boolean canOpen(Player p, INenCapability cap, Teacher t) {
        Umbrella u = t.umbrella();
        return !cap.hasUnlockedUmbrella(u.id()) && Bonds.passed(cap, t) && Bonds.refusal(p, cap, t) == null && !isTooFar(cap, t);
    }

    /** El tipo opuesto al suyo pide mucho nivel. */
    public static boolean isTooFar(INenCapability cap, Teacher t) {
        return cap.getNenType().isOpposite(t.type()) && cap.getHunterLevel() < HatsuTechnique.OPPOSITE_TYPE_MIN_LEVEL;
    }

    /** Abre la rama y enseña su primera técnica. */
    public static void open(ServerPlayer p, INenCapability cap, Teacher t) {
        if (!canOpen(p, cap, t)) return;
        Umbrella u = t.umbrella();
        cap.unlockUmbrella(u.id());
        cap.learnHatsu(u.rootTechniqueId());
        Bonds.meet(p, cap, t);
        NenCapabilityProvider.sync(p);
        Tutorial.once(p, "first_hatsu", "tutorial.myhunterxh.first_hatsu");
        PacketDistributor.sendToPlayer(p, new EpicUnlockPacket(u.id(), t.type().getColor()));
    }

    /** Aprende una técnica de una rama abierta. Se puede hacer desde el árbol, sin tener delante a quien la enseña. */
    public static void learn(ServerPlayer p, String umbrellaId, String techniqueId) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Umbrella u = HatsuUmbrellas.byId(umbrellaId);
        HatsuTechnique tech = HatsuRegistry.get(techniqueId);
        if (u == null || tech == null || !cap.isNenUnlocked()) return;
        Node node = u.nodes().stream().filter(n -> n.techniqueId().equals(techniqueId)).findFirst().orElse(null);
        if (node == null || !ready(p, cap, u, node)) return;

        if (!node.isRoot()) {
            take(p, ModItems.NEN_GEM.get(), gems(tech.rank()));
            take(p, ModItems.STAR_FRAGMENT.get(), fragments(tech.rank()));
            if (needsStatue(cap, node)) take(p, Essences.statue(tech.type(), tech.rank()), 1);
            cap.consumeAura(tech.trainingCost(), false);
        }
        cap.learnHatsu(techniqueId);
        Teacher t = Teacher.byId(u.mentorId());
        if (t != null) Bonds.add(p, cap, t, NenConfig.COMMON.bondBranch.get());
        NenCapabilityProvider.sync(p);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("item.totem.use"), SoundSource.PLAYERS, 0.7F, 1.3F);
        p.displayClientMessage(Component.translatable("mentor.myhunterxh.learned", Component.translatable(tech.nameKey())), false);
    }

    private static void take(ServerPlayer p, Item item, int count) {
        if (count > 0) p.getInventory().clearOrCountMatchingItems(s -> s.is(item), count, p.inventoryMenu.getCraftSlots());
    }
}
