package com.myhunterxh.company;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.HuntSyncPacket;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.prestige.Pouch;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mauro, el maestro de bestias. Hay uno en cada clan: espera junto a la hoguera desde que se planta el estandarte, se queda en cuanto
 * se le enseña algo cazado y, desde su pabellón, enseña los trucos de {@link Trick} y compra piezas. Va aparte del resto de la gente:
 * no cobra, no ocupa cama ni puesto y no se le puede despedir, así que nada del clan puede dejar a nadie sin él.
 */
public final class Huntmaster {

    public static final String NAME = "Mauro";
    /** De aquí sale su cara, y por aquí se le reconoce. */
    public static final long SEED = 0x4D_6175_726FL;
    /** Con qué se abre la pantalla del clan para que salga la suya. */
    public static final String FOCUS = "mauro";
    /** Nombre que gana el clan cuando se queda. */
    private static final int FAME = 8;

    private Huntmaster() {}

    public static Member figure(UUID owner) {
        Member m = new Member(new UUID(owner.getMostSignificantBits() ^ SEED, owner.getLeastSignificantBits() ^ SEED), NAME, SEED);
        java.util.Arrays.fill(m.attributes, 60);
        return m;
    }

    /** Por qué no se queda todavía, o null: quiere ver algo que hayas cazado tú. */
    public static Component refusal(HuntState hunt) { return hunt.feat(Trick.Feat.SPECIES) > 0 ? null : Clan.tr("mauro.hunt_first"); }

    /** Lo que compra: piezas de bestia. Lo que llevaba encima una persona, no. */
    public static boolean buys(ItemStack stack) {
        Prey prey = stack.getItem() instanceof HuntPartItem part && part.kind() != PartKind.BADGE ? PreyBook.byId(HuntPartItem.preyOf(stack)) : null;
        return prey != null && prey.kind() != Prey.Kind.PERSON && HuntGrade.of(stack) != null;
    }

    public static int price(Grade grade, int lodge) {
        return (int) Math.round(NenConfig.COMMON.huntmasterPays[grade.ordinal()].get() * (1 + lodge * NenConfig.COMMON.huntmasterLodge.get()));
    }

    /** Cuántas compra todavía hoy. */
    public static int left(HuntState hunt, Clan clan) { return Math.max(0, NenConfig.COMMON.huntmasterDay.get() - hunt.sold(clan.day())); }

    /** Lo que alguien lleva encima que le interesa, junto por piezas iguales y con lo mejor primero. */
    public static List<ItemStack> wares(Player p) {
        Map<String, ItemStack> out = new LinkedHashMap<>();
        for (ItemStack s : Pouch.all(p)) {
            if (!buys(s)) continue;
            ItemStack known = out.get(Offering.idOf(s));
            if (known == null) out.put(Offering.idOf(s), s.copy());
            else known.grow(s.getCount());
        }
        List<ItemStack> all = new ArrayList<>(out.values());
        all.sort(Comparator.comparing((ItemStack s) -> HuntGrade.of(s)).reversed());
        return all;
    }

    // ── Lo que se le pide ─────────────────────────────────────────────────────

    static Component act(ServerPlayer p, Clan clan, String[] a) {
        INenCapability cap = NenCapabilityProvider.get(p);
        String what = a.length > 1 ? a[1] : "";
        if (what.equals("join")) return join(clan, cap.hunt());
        if (!clan.hasMauro) return null;
        if (clan.banner == null || p.level().dimension() != Level.OVERWORLD || !clan.banner.closerThan(p.blockPosition(), Clan.RADIUS)) return Clan.tr("mauro.come");
        if (what.equals("learn") && a.length > 2) return learn(p, clan, cap.hunt(), Trick.byId(a[2]));
        if (what.equals("sell") && a.length > 5) return sell(p, clan, cap, a[2] + "|" + a[3] + "|" + a[4], Integer.parseInt(a[5]));
        return null;
    }

    private static Component join(Clan clan, HuntState hunt) {
        if (clan.hasMauro) return null;
        Component no = refusal(hunt);
        if (no != null) return no;
        clan.hasMauro = true;
        clan.addFame(FAME);
        clan.report(1, "mauro", NAME);
        return Clan.tr("mauro.joined");
    }

    private static Component learn(ServerPlayer p, Clan clan, HuntState hunt, Trick trick) {
        if (trick == null || !trick.isReady(hunt, clan.levelOf(BuildingKind.PABELLON))) return null;
        hunt.learn(trick);
        HuntSyncPacket.send(p);
        p.playNotifySound(ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.3F);
        return Clan.tr("mauro.learned", trick.label());
    }

    private static Component sell(ServerPlayer p, Clan clan, INenCapability cap, String id, int count) {
        List<ItemStack> have = wares(p).stream().filter(s -> Offering.idOf(s).equals(id)).toList();
        if (have.isEmpty() || count < 1) return null;
        int n = Math.min(Math.min(count, have.get(0).getCount()), left(cap.hunt(), clan));
        if (n == 0) return Clan.tr("mauro.enough");
        int paid = n * price(HuntGrade.of(have.get(0)), clan.levelOf(BuildingKind.PABELLON));
        Pouch.spend(p, s -> Offering.idOf(s).equals(id), n);
        cap.hunt().sell(clan.day(), n);
        cap.addJenny(paid);
        NenCapabilityProvider.sync(p);
        HuntSyncPacket.send(p);
        p.playNotifySound(ModSounds.vanilla("entity.villager.trade"), SoundSource.PLAYERS, 0.6F, 1.0F);
        return Clan.tr("mauro.sold", n, paid);
    }
}
