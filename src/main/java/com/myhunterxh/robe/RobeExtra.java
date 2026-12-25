package com.myhunterxh.robe;

import java.util.Locale;

/** Lo que se lleva puesto y se ve: cada cosa se puede esconder sin quitársela. */
public enum RobeExtra {
    HELMET, CHEST, LEGS, BOOTS,
    /** La capa de la cuenta y los élitros. */
    CAPE;

    public String key() { return "screen.myhunterxh.robe.extra." + name().toLowerCase(Locale.ROOT); }
}
