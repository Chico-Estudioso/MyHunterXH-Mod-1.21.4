package com.myhunterxh.phone;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/**
 * <b>Arco del Inframundo — "La Guerra de las Familias"</b> (continuación de la historia, original de
 * este HxH). <b>Puente de poder entre el Examen de Cazador y Greed Island</b> (★1 → ★3).
 *
 * <p>El bajo mundo portuario está en guerra: <b>el Corazón Carmesí</b> —un sindicato Nen cuyo núcleo
 * late escarlata y cuyos miembros visten púrpura— descabeza a las viejas familias no por oro, sino
 * para <b>robar su aura</b>. Persiguen una reliquia, el <b>Ojo de Aura</b>. La Asociación (Netero)
 * manda al jugador a infiltrarse y detenerlos. Kurapika aparece como aliado (guardaespaldas de la
 * <b>Familia Sorède</b>); el guía diario es <b>el Corredor</b>, un fixer del bajo mundo.</p>
 *
 * <p>El arco navega la <b>elección de bando</b> (reputación Mafia ↔ Asociación) y el <b>desenlace se
 * ramifica</b> según cuál domine. Los golpes clave son <b>combate real</b>: derrotar a la Arteria
 * Carmesí abre el clímax, y derrotar al Corazón Escarlata cierra el arco. Reutiliza {@code storyStage}
 * (valores ≥ 5); el hilo de mentores solo exige {@code >= 4}, así que no se ve afectado.</p>
 */
public final class UnderworldStory {

    private UnderworldStory() {}

    /** Primer stage del arco (lo fija {@link NeteroStory} al encaminarte al bajo mundo). */
    public static final int START_STAGE = 5;
    private static final int STAGE_KURAPIKA = 6;   // Kurapika te contacta: revela al Corazón Carmesí
    private static final int STAGE_INFILTRATE = 7; // te infiltras; caza a la Arteria Carmesí
    private static final int STAGE_CLIMAX = 8;     // enfréntate al Corazón Escarlata
    private static final int STAGE_RESOLVED = 9;   // arco cerrado (epílogo según bando)

    /** Reputación Mafia de partida (por defecto en la capability); "> base" = ya tocaste el bajo mundo. */
    private static final int MAFIA_BASELINE = -50;

    /** Marca en los enemigos de una emboscada: de qué jugador son. */
    private static final String AMBUSH_OWNER = "UnderworldAmbushOwner";
    /** Radio en el que se busca una emboscada en curso antes de crear otra. */
    private static final double AMBUSH_RADIUS = 96.0;

    /** El Corredor te avala ante las familias durante el arco; después, solo si te ganaste su confianza. */
    public static boolean isVouched(INenCapability cap) {
        int stage = cap.getStoryStage();
        return stage >= START_STAGE && (stage < STAGE_RESOLVED || sidesWithFamilies(cap));
    }

    /**
     * ¿De qué lado estás? Con las familias si su reputación contigo es positiva: se empieza en -50, así que
     * hay que haber hecho varios trabajos suyos. Comparar con la de la Asociación no valía, porque esa ya
     * viene subida de las misiones anteriores al arco.
     */
    private static boolean sidesWithFamilies(INenCapability cap) {
        return cap.getReputationMafia() > 0;
    }

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        int stage = cap.getStoryStage();
        if (stage < START_STAGE) {
            say(sp, "Aún no es tu momento, novato. Cuando la Asociación te mande al bajo mundo, hablamos.");
            return;
        }

        switch (stage) {
            case START_STAGE -> stageStart(sp, cap);
            case STAGE_KURAPIKA -> stageKurapika(sp, cap);
            case STAGE_INFILTRATE -> stageInfiltrate(sp, cap);
            case STAGE_CLIMAX -> stageClimax(sp, cap);
            default -> epilogue(sp, cap); // STAGE_RESOLVED en adelante
        }
    }

    // ── Stage 5: el aviso ────────────────────────────────────────────────────
    private static void stageStart(ServerPlayer sp, INenCapability cap) {
        say(sp, "Así que Netero te envía. El puerto bajo es un polvorín: las viejas familias caen una a una.");
        say(sp, "Es §fel Corazón Carmesí§7: su núcleo late escarlata, sus miembros visten púrpura. No roban "
                + "oro... roban §baura§7, vaciando a usuarios de Nen.");
        say(sp, "§7Primero, gánate un nombre aquí abajo. Acepta trabajos de la mafia o repórtalos a la Asociación:");
        say(sp, "§7• Habla con el §fJefe Mafioso§7 en una Guarida. Le he dicho que vienes de mi parte: te dará "
                + "trabajo y sus hombres no te tocarán, si tú no les tocas a ellos.");
        say(sp, "§7• O cumple §fcontratos de la Asociación§7 y limpia el bajo mundo (reputación Asociación).");
        if (engagedUnderworld(cap)) {
            advance(sp, cap, STAGE_KURAPIKA);
            say(sp, "§7...ya te mueves por aquí. Bien. Alguien quiere verte. Vuelve a llamarme.");
        } else {
            say(sp, "§8[Objetivo] Gana reputación en el bajo mundo (Mafia o Asociación) y vuelve a llamarme.");
        }
    }

    // ── Stage 6: Kurapika ─────────────────────────────────────────────────────
    private static void stageKurapika(ServerPlayer sp, INenCapability cap) {
        say(sp, "El que quería verte es §fKurapika§7. Trabaja de guardaespaldas para la §fFamilia Sorède§7.");
        line(sp, "§e[Kurapika] §fEl Corazón Carmesí caza a usuarios de Nen y les §bextrae el aura§f. Van tras "
                + "una reliquia —el §bOjo de Aura§f— que multiplicaría su poder. Hay que adelantarse.");
        if (cap.getHunterRank().ordinal() >= HunterRank.STAR_1.ordinal()) {
            advance(sp, cap, STAGE_INFILTRATE);
            say(sp, "§7Tienes rango para esto. Su brazo ejecutor es §fla Arteria Carmesí§7. Encuéntrala e "
                    + "interrógala... o acábala. Vuelve a llamarme cuando estés listo para el golpe.");
        } else {
            say(sp, "§8[Objetivo] Alcanza rango §fCazador ★1§8 para que te dejen entrar al bajo mundo profundo.");
        }
    }

    // ── Stage 7: infiltración → caza a la Arteria Carmesí ─────────────────────
    private static void stageInfiltrate(ServerPlayer sp, INenCapability cap) {
        if (cap.getHunterRank().ordinal() < HunterRank.STAR_2.ordinal() && cap.getReputationMafia() < 25) {
            say(sp, "Aún no te has ganado su confianza. La Arteria no se deja ver por cualquiera.");
            say(sp, "§8[Objetivo] Gánatelos: rango §fCazador ★2§8 o §freputación Mafia ≥ 25§8.");
            return;
        }
        if (ambushActive(sp)) {
            say(sp, "¿Me llamas ahora? ¡La tienes encima! Acaba con §5la Arteria Carmesí§f.");
            return;
        }
        say(sp, "Te he colado en el §fmercado negro§7. En cuanto te hueles la trampa, saltan: §fla Arteria "
                + "Carmesí§7 y su escolta púrpura. Acaba con ella y sabremos dónde late el Corazón.");
        spawnEnemy(sp, ModWorldNpcs.CARMESI_ARTERIA, "§5la Arteria Carmesí");
        spawnGrunts(sp, ModWorldNpcs.CARMESI_PURPURA, 2);
        sp.sendSystemMessage(Component.literal("§8[Objetivo] Derrota a §5la Arteria Carmesí§8 (y su escolta)."));
    }

    // ── Stage 8: el golpe final → enfréntate al Corazón Escarlata ─────────────
    private static void stageClimax(ServerPlayer sp, INenCapability cap) {
        if (cap.getHunterRank().ordinal() < HunterRank.STAR_3.ordinal()) {
            say(sp, "El Corazón Escarlata que lidera el sindicato es letal. Aún no estás a su altura.");
            say(sp, "§8[Objetivo] Alcanza rango §fCazador ★3§8 antes del enfrentamiento final.");
            return;
        }
        if (ambushActive(sp)) {
            say(sp, "¡No cuelgues, pelea! §4El Corazón Escarlata§f sigue en pie.");
            return;
        }
        say(sp, "Es la hora. La subasta del §bOjo de Aura§7 es la carnada: §4el Corazón Escarlata§7 asalta el "
                + "mercado negro a por ella, con la Arteria y sus miembros. Acábalo y el sindicato caerá con él.");
        sp.sendSystemMessage(Component.literal("§4§l⚠ ¡El Corazón Carmesí asalta el mercado negro!"));
        spawnEnemy(sp, ModWorldNpcs.CARMESI_CORAZON, "§4el Corazón Escarlata");
        spawnEnemy(sp, ModWorldNpcs.CARMESI_ARTERIA, "§5Arteria Carmesí");
        spawnGrunts(sp, ModWorldNpcs.CARMESI_PURPURA, 2);
        sp.sendSystemMessage(Component.literal("§8[Objetivo] Derrota a §4el Corazón Escarlata§8."));
    }

    private static void epilogue(ServerPlayer sp, INenCapability cap) {
        boolean mafiaSide = sidesWithFamilies(cap);
        if (mafiaSide) {
            say(sp, "El puerto bajo es tuyo. Si necesitas trabajo sucio, ya sabes dónde encontrarme.");
        } else {
            say(sp, "El puerto respira tranquilo gracias a ti. Sigue tu camino, Cazador.");
        }
        say(sp, "§7Has probado que estás a la altura. El siguiente escalón es §fGreed Island§7: consigue una "
                + "carta de jefe y demuestra tu valía contra los grandes.");
    }

    // ── Enganches de combate (llamados desde UnderworldEvents al morir el objetivo) ──

    /** Derrotada la Arteria Carmesí: abre el clímax contra el Corazón Escarlata. */
    public static void onArteriaDefeated(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.getStoryStage() != STAGE_INFILTRATE) return;
        advance(sp, cap, STAGE_CLIMAX);
        line(sp, "§e[Kurapika] §fLa Arteria ha caído. Confesó dónde late el Corazón antes del final. Prepárate: "
                + "el Corazón Escarlata sabrá que vas a por él.");
        say(sp, "§7Cuando tengas rango §fCazador ★3§7, llámame para el golpe final.");
    }

    /** Derrotado el Corazón Escarlata: cierra el arco con desenlace ramificado y recompensa. */
    public static void onCorazonDefeated(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.getStoryStage() != STAGE_CLIMAX) return;
        advance(sp, cap, STAGE_RESOLVED);
        boolean mafiaSide = sidesWithFamilies(cap);
        if (mafiaSide) {
            say(sp, "Lo hiciste a la manera de las familias: caos, sangre y un trono vacío que ahora es tuyo por derecho.");
            line(sp, "§e[Kurapika] §fNo apruebo tus métodos... pero el Corazón Carmesí ha caído y el Ojo de Aura está a salvo.");
            say(sp, "§6El bajo mundo te teme y te respeta. La Familia Sorède te debe una.");
        } else {
            say(sp, "Lo hiciste a la manera de la Asociación: limpio, justo, sin caer en su juego. Netero estará orgulloso.");
            line(sp, "§e[Kurapika] §fGracias a ti, el Ojo de Aura no caerá en manos equivocadas. Tienes mi respeto, Cazador.");
            say(sp, "§6Has desmantelado el Corazón Carmesí y devuelto la paz al puerto bajo.");
        }
        grantReward(sp, cap, mafiaSide);
        say(sp, "§7Con esto dejas de ser un novato. El siguiente paso es §fGreed Island§7: los verdaderos "
                + "monstruos te esperan allí. Consigue una carta de jefe.");
    }

    // ── Utilidades ────────────────────────────────────────────────────────────

    private static boolean engagedUnderworld(INenCapability cap) {
        return cap.getReputationMafia() > MAFIA_BASELINE || cap.getReputationAssociation() > 0;
    }

    /** ¿Sigue viva cerca una emboscada de este jugador? Evita jefes repetidos al volver a llamar. */
    private static boolean ambushActive(ServerPlayer sp) {
        String owner = sp.getUUID().toString();
        return !sp.serverLevel().getEntitiesOfClass(WorldNpcEntity.class,
                sp.getBoundingBox().inflate(AMBUSH_RADIUS),
                e -> e.isAlive() && isBoss(e.getType())
                        && owner.equals(e.getPersistentData().getString(AMBUSH_OWNER))).isEmpty();
    }

    private static boolean isBoss(EntityType<?> type) {
        return type == ModWorldNpcs.CARMESI_ARTERIA.get() || type == ModWorldNpcs.CARMESI_CORAZON.get();
    }

    /** Genera un jefe del sindicato delante del jugador y lo pone a atacarle (emboscada de historia). */
    private static void spawnEnemy(ServerPlayer sp, Supplier<EntityType<WorldNpcEntity>> type, String name) {
        Mob e = ambusher(sp, type, sp.blockPosition().relative(sp.getDirection(), 4));
        if (e == null) return;
        e.setCustomName(Component.literal(name));
        e.setCustomNameVisible(true);
        sp.serverLevel().playSound(null, sp.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.wither.spawn"),
                net.minecraft.sounds.SoundSource.HOSTILE, 0.7F, 1.3F);
    }

    /** Crea un enemigo de la emboscada: marcado como tuyo, atacándote y con fecha de caducidad. */
    private static Mob ambusher(ServerPlayer sp, Supplier<EntityType<WorldNpcEntity>> type, BlockPos wanted) {
        ServerLevel level = sp.serverLevel();
        Mob e = type.get().spawn(level, freeSpot(level, type.get(), wanted, sp.blockPosition()),
                EntitySpawnReason.EVENT);
        if (e == null) return null;
        e.setPersistenceRequired();
        e.getPersistentData().putString(AMBUSH_OWNER, sp.getUUID().toString());
        e.setTarget(sp);
        // Si huyes, no se quedan para siempre: desaparecen y puedes volver a llamar.
        PhoneDuels.track(e.getUUID(), level.dimension().location().toString(), level.getGameTime()
                + com.myhunterxh.common.config.NenConfig.COMMON.phoneAmbushDespawnSeconds.get() * 20L);
        return e;
    }

    /** Sitio donde quepa, cerca del pedido: ni dentro de una pared ni en el aire. Si no hay, junto al jugador. */
    private static BlockPos freeSpot(ServerLevel level, EntityType<?> type, BlockPos wanted, BlockPos fallback) {
        for (int dy : new int[]{0, 1, -1, 2, -2, 3}) {
            BlockPos p = wanted.above(dy);
            if (!level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()
                    && level.noCollision(type.getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))) {
                return p;
            }
        }
        return fallback;
    }

    private static void grantReward(ServerPlayer sp, INenCapability cap, boolean mafiaSide) {
        int jenny = 5000;
        cap.addJenny(jenny);
        // Botín: Ficha de Gacha + la reliquia del arco (el Ojo de Aura, trofeo de bando).
        giveItem(sp, new ItemStack(ModItems.GACHA_TOKEN.get()));
        giveItem(sp, new ItemStack(ModItems.OJO_DE_AURA.get()));
        NenCapabilityProvider.sync(sp);
        String botin = mafiaSide
                ? "reclamas el §bOjo de Aura§f para las familias"
                : "aseguras el §bOjo de Aura§f para la Asociación";
        sp.sendSystemMessage(Component.literal("§b[Teléfono] §fRecompensa del arco del Inframundo: §e"
                + jenny + " Jenny§f, una §dFicha de Gacha§f y " + botin + "."));
    }

    private static void giveItem(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
    }

    /** Genera una escolta de rasos alrededor del jugador (asalto del mercado negro). */
    private static void spawnGrunts(ServerPlayer sp, Supplier<EntityType<WorldNpcEntity>> type, int count) {
        for (int i = 0; i < count; i++) {
            ambusher(sp, type, sp.blockPosition().offset((i % 2 == 0) ? 3 : -3, 0, 3 + i));
        }
    }

    private static void advance(ServerPlayer sp, INenCapability cap, int stage) {
        if (cap.getStoryStage() >= stage) return;
        cap.setStoryStage(stage);
        NenCapabilityProvider.sync(sp);
    }

    /** Voz del Corredor (fixer del bajo mundo). */
    private static void say(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal("§8[Corredor] §f" + s));
    }

    /** Voz de otro personaje dentro del diálogo (Kurapika, etc.), ya con su propio prefijo/color. */
    private static void line(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal(s));
    }
}
