package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldStory;

/**
 * Contactos del Teléfono de Cazador y su lógica de desbloqueo (derivada del progreso del
 * jugador, sin almacenamiento extra). Estos contactos NO son mentores: solo sirven para
 * diálogos de historia y duelos de progresión.
 */
public final class PhoneContacts {

    private PhoneContacts() {}

    public enum Contact {
        GON("gon", "Gon (futuro)", false),
        HISOKA("hisoka", "Hisoka", true),
        KURAPIKA("kurapika", "Kurapika", true),
        NETERO("netero", "Netero", false),
        CORREDOR("corredor", "el Corredor", false),
        SOREDE("sorede", "Familia Sorède", false);

        public final String id;
        public final String displayName;
        /** Si el contacto admite "Convocar duelo". */
        public final boolean duel;

        Contact(String id, String displayName, boolean duel) {
            this.id = id;
            this.displayName = displayName;
            this.duel = duel;
        }

        public static Contact byId(String id) {
            for (Contact c : values()) if (c.id.equals(id)) return c;
            return null;
        }
    }

    /** ¿El jugador tiene desbloqueado este contacto? */
    public static boolean unlocked(INenCapability cap, Contact c) {
        if (cap == null) return false;
        return switch (c) {
            case GON -> cap.isNenUnlocked();
            case HISOKA -> cap.getHunterLevel() >= NenConfig.COMMON.phoneHisokaUnlockLevel.get();
            case KURAPIKA -> cap.getMissionsCompleted() >= NenConfig.COMMON.phoneKurapikaBountyMissions.get();
            case NETERO -> cap.getStoryStage() >= NenConfig.COMMON.phoneNeteroStoryStage.get();
            case CORREDOR -> cap.getStoryStage() >= UnderworldStory.START_STAGE;
            case SOREDE -> UnderworldChapter.reached(cap, UnderworldChapter.CARAVANA);
        };
    }

    /** CSV de ids desbloqueados, para enviar al cliente al abrir el teléfono. */
    public static String unlockedCsv(INenCapability cap) {
        StringBuilder sb = new StringBuilder();
        for (Contact c : Contact.values()) {
            if (unlocked(cap, c)) {
                if (sb.length() > 0) sb.append(',');
                sb.append(c.id);
            }
        }
        return sb.toString();
    }
}
