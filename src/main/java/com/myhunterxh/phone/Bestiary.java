package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * Catálogo de Intel/Bestiario del Teléfono de Cazador. Cada entrada describe una entidad notable
 * del mod (mentores, rivales, amenazas, aliados). El jugador "descubre" una entrada al combatir o
 * cruzarse con la entidad (o al recibir su contacto), revelando su ficha en el Teléfono.
 */
public final class Bestiary {

    private Bestiary() {}

    /** Categoría de una ficha, usada para agrupar/colorear en el Teléfono. */
    public enum Category { MENTOR, RIVAL, AMENAZA, ALIADO }

    /**
     * Una ficha del bestiario.
     *
     * @param id      id de entidad (path del registro, p. ej. "gon")
     * @param display nombre visible
     * @param cat     categoría
     * @param type    tipo de Nen (o {@code null} si no aplica)
     * @param intel   descripción/intel
     */
    public record Entry(String id, String display, Category cat, NenType type, String intel) {}

    private static final List<Entry> ENTRIES = List.of(
            // ── Mentores principiantes ───────────────────────────────────────────
            new Entry("gon", "Gon Freecss", Category.MENTOR, NenType.ENHANCER,
                    "Potenciador de instinto feroz. Su Jajanken concentra el aura en piedra, papel o tijera."),
            new Entry("killua", "Killua Zoldyck", Category.MENTOR, NenType.TRANSMUTER,
                    "Asesino de los Zoldyck. Transmuta su aura en electricidad; letal a corta distancia."),
            new Entry("leorio", "Leorio Paradinight", Category.MENTOR, NenType.EMITTER,
                    "Médico aspirante. Emisor: proyecta su aura a distancia con su puño de Nen."),
            new Entry("kurapika", "Kurapika", Category.MENTOR, NenType.CONJURER,
                    "Último de los Kurta. Conjura cadenas de Nen; mortal contra el Genei Ryodan."),
            new Entry("illumi", "Illumi Zoldyck", Category.MENTOR, NenType.MANIPULATOR,
                    "Asesino Zoldyck. Manipula a sus víctimas clavándoles agujas de Nen."),
            new Entry("pairo", "Pairo", Category.MENTOR, NenType.SPECIALIST,
                    "Amigo de la infancia de Kurapika. Su Nen percibe lo que otros no pueden ver."),
            // ── Mentores avanzados ───────────────────────────────────────────────
            new Entry("biscuit", "Biscuit Krueger", Category.MENTOR, NenType.ENHANCER,
                    "Maestra entrenadora tras una apariencia infantil. Refuerza y sana con su aura."),
            new Entry("hisoka", "Hisoka Morow", Category.RIVAL, NenType.TRANSMUTER,
                    "Combatiente impredecible y sádico. Su Bungee Gum es goma y chicle a la vez."),
            new Entry("razor", "Razor", Category.MENTOR, NenType.EMITTER,
                    "Guardián de Greed Island. Lanza esferas de aura devastadoras."),
            new Entry("shizuku", "Shizuku", Category.MENTOR, NenType.CONJURER,
                    "Genei Ryodan. Conjura a Deme-chan, una aspiradora que devora todo lo no-vivo."),
            new Entry("kortopi", "Kortopi", Category.MENTOR, NenType.CONJURER,
                    "Genei Ryodan. Copia objetos con Gallery Fake durante 24 horas."),
            new Entry("pouf", "Shaiapouf", Category.AMENAZA, NenType.MANIPULATOR,
                    "Guardia Real de Meruem. Manipula a sus enemigos con su polvo de escamas."),
            // ── Mentores maestros ────────────────────────────────────────────────
            new Entry("uvogin", "Uvogin", Category.RIVAL, NenType.ENHANCER,
                    "El mayor poder bruto del Genei Ryodan. Su Big Bang Impact arrasa cuanto toca."),
            new Entry("silva", "Silva Zoldyck", Category.MENTOR, NenType.TRANSMUTER,
                    "Cabeza de los Zoldyck. Asesino de élite, frío y demoledor."),
            new Entry("meruem", "Meruem", Category.AMENAZA, NenType.EMITTER,
                    "Rey de las Quimeras Hormiga. Poder absoluto: derrótalo en duelo para aprender de él."),
            new Entry("neferpitou", "Neferpitou", Category.AMENAZA, NenType.CONJURER,
                    "Guardia Real. Terpsichora y Doctor Blythe: manipulación y curación letales."),
            new Entry("morel", "Morel Mackernasey", Category.MENTOR, NenType.MANIPULATOR,
                    "Cazador veterano. Su Deep Purple invoca ejércitos de humo."),
            new Entry("ging", "Ging Freecss", Category.MENTOR, NenType.SPECIALIST,
                    "Padre de Gon y Cazador legendario. Solo los Cazadores ★3 logran que les enseñe."),
            // ── No-mentores ──────────────────────────────────────────────────────
            new Entry("candidate", "Aspirante rival", Category.AMENAZA, null,
                    "Aspirante del Examen de Cazador. Hostil y dispuesto a todo por aprobar."),
            new Entry("netero", "Isaac Netero", Category.ALIADO, null,
                    "Presidente de la Asociación de Cazadores. Maestro supremo de Nen."),
            new Entry("examiner", "Examinador", Category.ALIADO, null,
                    "Examinador oficial. Evalúa a los aspirantes en las fases del examen."),
            new Entry("nen_beast", "Bestia de Nen", Category.ALIADO, null,
                    "Familiar conjurado con tu aura. Su poder escala contigo."),
            // ── Enemigos del mundo ───────────────────────────────────────────────
            new Entry("delincuente_nen", "Delincuente con Nen", Category.AMENAZA, NenType.ENHANCER,
                    "Aprendió a encender el aura en la calle, sin maestro. Pega fuerte y piensa poco."),
            new Entry("asesino_sueldo", "Asesino a Sueldo", Category.AMENAZA, NenType.TRANSMUTER,
                    "Rápido y callado. Si lo ves venir, ya va por el segundo encargo."),
            new Entry("cazador_renegado", "Cazador Renegado", Category.AMENAZA, NenType.SPECIALIST,
                    "Tuvo licencia y la vendió. Conoce los trucos de la Asociación."),
            new Entry("jefe_mafioso", "Jefe Mafioso", Category.AMENAZA, null,
                    "Manda sobre una familia entera. No usa Nen: usa a los demás."),
            new Entry("carmesi_purpura", "Miembro Púrpura", Category.AMENAZA, NenType.ENHANCER,
                    "La sangre del Corazón Carmesí. Uno cansa; lo malo es que nunca viene solo."),
            new Entry("carmesi_verdugo", "Verdugo Púrpura", Category.AMENAZA, NenType.EMITTER,
                    "Cobra las deudas del sindicato desde lejos."),
            new Entry("carmesi_arteria", "Arteria Carmesí", Category.AMENAZA, NenType.MANIPULATOR,
                    "Teniente del sindicato: por ella pasan las órdenes. Te debilita antes de rematar."),
            new Entry("carmesi_corazon", "Corazón Escarlata", Category.AMENAZA, NenType.SPECIALIST,
                    "La cabeza del Corazón Carmesí. Su Ten frena casi todo: hay que llegar entrenado."),
            new Entry("forzado", "Forzado", Category.AMENAZA, NenType.ENHANCER,
                    "Le abrieron los nodos a la fuerza. Pega fuerte y se consume solo: aguanta y no lo persigas."),
            new Entry("carmesi_vena", "La Vena", Category.AMENAZA, NenType.TRANSMUTER,
                    "Teniente del Corazón Carmesí. Si chisporrotea, date la vuelta: ya la tienes detrás."),
            new Entry("carmesi_sangrador", "El Sangrador", Category.AMENAZA, NenType.CONJURER,
                    "Dirige el taller donde se saca el aura. Vale lo que valen sus máquinas."),
            new Entry("soldado_peligroso", "Soldado Peligroso", Category.AMENAZA, NenType.MANIPULATOR,
                    "Mercenario de campamento con instrucción de Nen. Dispara y se cubre."),
            new Entry("mercenario_elite", "Mercenario de Élite", Category.AMENAZA, NenType.ENHANCER,
                    "Cobra caro y rápido. De los golpes más duros que hay sin subir a un maestro."),
            new Entry("guardia_real", "Guardia Real", Category.AMENAZA, NenType.SPECIALIST,
                    "Escolta de reyes. Mucha vida y peor genio."),
            new Entry("porpora_centinela", "Centinela de Pórpora", Category.AMENAZA, NenType.ENHANCER,
                    "Guardián de la Pórpora. Lleva siglos sin moverse de su puesto."),
            new Entry("porpora_alquimista", "Alquimista de Pórpora", Category.AMENAZA, NenType.TRANSMUTER,
                    "Cambia su aura a mitad de pelea y la lanza de lejos."),
            new Entry("porpora_espectro", "Espectro de Pórpora", Category.AMENAZA, NenType.EMITTER,
                    "Aura sin cuerpo que la retenga."),
            new Entry("porpora_conjurador", "Conjurador de Pórpora", Category.AMENAZA, NenType.CONJURER,
                    "Materializa lo que necesita, justo cuando lo necesita."),
            new Entry("porpora_titiritero", "Titiritero de Pórpora", Category.AMENAZA, NenType.MANIPULATOR,
                    "Te frena primero y te golpea después."),
            new Entry("porpora_vidente", "Vidente de Pórpora", Category.AMENAZA, NenType.SPECIALIST,
                    "Sabe por dónde vas a atacar. La más fuerte de los guardianes."),
            new Entry("el_primero", "El Primero", Category.AMENAZA, null,
                    "No tiene tipo de Nen. No cabe en ninguna ficha. El talismán era suyo."),
            // ── Bestias alfa de Pórpora ───────────────────────────────────────
            new Entry("alpha_roach", "Cucaracha de Fuego", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa de la Pradera. Embiste en línea recta y escupe brasas. Si arde el suelo, ya has llegado tarde."),
            new Entry("alpha_wolf", "Lobo Hueco", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa del Bosque. Salta donde estás, no donde vas a estar: no te quedes quieto."),
            new Entry("alpha_tiger", "Tigre Blanco", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa de la Sierra. Sus zarpas valen una fortuna. Los que lo saben no suelen volver."),
            new Entry("alpha_turtle", "Tortuga de Guerra", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa de la Costa. Lenta y casi imposible de mover. Pégate a ella cuando gire la cola."),
            new Entry("alpha_stalker", "Acechador", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa del Pantano. Primero la tela, luego el salto."),
            new Entry("alpha_worm", "Gusano Reptante", Category.AMENAZA, NenType.ENHANCER,
                    "Alfa del Altiplano. Si desaparece, mira al suelo y corre."));

    public static List<Entry> all() {
        return ENTRIES;
    }

    public static Entry byId(String id) {
        if (id == null) return null;
        for (Entry e : ENTRIES) {
            if (e.id().equals(id)) return e;
        }
        return null;
    }

    /**
     * Descubre la ficha de una entidad del mod si está en el catálogo. Avisa al jugador y
     * sincroniza la primera vez. Seguro de llamar con cualquier entidad (ignora las externas).
     */
    public static void discover(ServerPlayer sp, Entity e) {
        if (sp == null || e == null) return;
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        if (!MyHunterXH.MOD_ID.equals(key.getNamespace())) return;
        Entry entry = byId(key.getPath());
        if (entry == null) return;
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.discoverBestiary(entry.id())) {
            com.myhunterxh.nen.system.HunterAttributes.train(sp, cap, com.myhunterxh.nen.HunterAttribute.PERCEPCION,
                    com.myhunterxh.common.config.NenConfig.COMMON.attrEffortBestiary.get());
            NenCapabilityProvider.sync(sp);
            sp.displayClientMessage(Component.literal("§b[Intel] §fNueva ficha de bestiario: §e"
                    + entry.display()), true);
        }
    }

    /** Marca una ficha como descubierta por su id (p. ej. al recibir el contacto de un mentor). */
    public static void discoverId(ServerPlayer sp, String id) {
        if (sp == null || byId(id) == null) return;
        INenCapability cap = NenCapabilityProvider.get(sp);
        cap.discoverBestiary(id);
    }
}
