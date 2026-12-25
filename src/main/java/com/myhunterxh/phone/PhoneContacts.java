package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Los contactos de la historia. Se abren solos según por dónde se vaya. Los instructores son otra cosa: {@code mentor/Bonds}. */
public final class PhoneContacts {

    private PhoneContacts() {}

    public enum Contact {
        GON("gon"),
        NETERO("netero"),
        /** Nadie le ha visto la cara. */
        CORREDOR(""),
        SOREDE("jefe_mafioso");

        public final String id = name().toLowerCase(java.util.Locale.ROOT);
        /** El personaje que se enseña; vacío si no se sabe. */
        public final String face;

        Contact(String face) { this.face = face; }

        public Component label() { return Component.translatable("phone.myhunterxh.contact." + id); }
    }

    public static boolean unlocked(INenCapability cap, Contact c) {
        return switch (c) {
            case GON -> cap.isNenUnlocked();
            case NETERO -> cap.getStoryStage() >= NenConfig.COMMON.phoneNeteroStoryStage.get();
            case CORREDOR -> cap.getStoryStage() >= UnderworldStory.START_STAGE;
            case SOREDE -> UnderworldChapter.reached(cap, UnderworldChapter.CARAVANA);
        };
    }

    /** Los abiertos, separados por comas, para la pantalla. */
    public static String unlockedCsv(INenCapability cap) {
        return Arrays.stream(Contact.values()).filter(c -> unlocked(cap, c)).map(c -> c.id).collect(Collectors.joining(","));
    }
}
