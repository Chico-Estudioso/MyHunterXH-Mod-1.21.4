package com.myhunterxh.nen;

/**
 * Rol (trabajo extra) que el jugador elige tras pasar el examen de Cazador. Cada rol
 * tiene su propio marcador de prestigio (en lugar de estrellas) y un bonus de atributo
 * base de Minecraft que escala con el prestigio acumulado.
 *
 * <p>El prestigio es independiente del rango de Cazador (estrellas/XP): se gana con la
 * actividad propia del rol y mejora atributos vanilla vía {@code AttributeModifier} en
 * {@link com.myhunterxh.nen.system.RoleAttributes}.</p>
 */
public enum HunterRole {
    /** Sin rol elegido todavia (estado por defecto tras el examen). */
    NONE("none", "Sin rol", "", 0x999999, AttributeKind.NONE, 0.0),
    /** Cazador clasico: prestigio en estrellas, mejora el dano con Nen. */
    HUNTER("hunter", "Cazador", "★", 0xFFD700, AttributeKind.NEN_DAMAGE, 0.04),
    /** Outlaw: prestigio en calaveras, mejora la velocidad de movimiento. */
    OUTLAW("outlaw", "Forajido", "☠", 0x9B30FF, AttributeKind.MOVE_SPEED, 0.02),
    /** Cazador de tesoros: prestigio en coronas, mejora la resistencia a dano. */
    TREASURE("treasure", "Cazador de Tesoros", "♛", 0xFFC125, AttributeKind.ARMOR, 0.5),
    /** Cazarrecompensas: prestigio en insignias, bonus en TODOS los contratos. */
    BOUNTY("bounty", "Cazarrecompensas", "◎", 0xFF4500, AttributeKind.CONTRACT_BONUS, 0.05),
    /** Medico: prestigio en cruces, mejora la regeneracion pasiva. */
    MEDIC("medic", "Médico", "✚", 0x44FF88, AttributeKind.REGEN, 0.0),
    /** Buscador: prestigio en lupas, vision nocturna y deteccion de estructuras. */
    SEEKER("seeker", "Buscador", "⚲", 0x55CCFF, AttributeKind.SEEKER, 0.0);

    /** Tipo de bonus que el rol mejora al ganar prestigio. */
    public enum AttributeKind { NONE, NEN_DAMAGE, MOVE_SPEED, ARMOR, CONTRACT_BONUS, REGEN, SEEKER }

    private final String serialName;
    private final String displayName;
    private final String prestigeIcon;
    private final int color;
    private final AttributeKind attributeKind;
    private final double bonusPerPrestige;

    HunterRole(String serialName, String displayName, String prestigeIcon, int color,
               AttributeKind attributeKind, double bonusPerPrestige) {
        this.serialName = serialName;
        this.displayName = displayName;
        this.prestigeIcon = prestigeIcon;
        this.color = color;
        this.attributeKind = attributeKind;
        this.bonusPerPrestige = bonusPerPrestige;
    }

    public String getSerialName() { return serialName; }
    public String getDisplayName() { return displayName; }
    /** Icono unicode del marcador de prestigio (★ calavera corona insignia cruz lupa). */
    public String getPrestigeIcon() { return prestigeIcon; }
    public int getColor() { return color; }
    public AttributeKind getAttributeKind() { return attributeKind; }
    /** Magnitud del bonus por punto de prestigio (interpretado segun {@link AttributeKind}). */
    public double getBonusPerPrestige() { return bonusPerPrestige; }

    public String getTranslationKey() { return "role.myhunterxh." + serialName; }
    public String getPrestigeLabelKey() { return "role.myhunterxh." + serialName + ".prestige"; }

    public static HunterRole byName(String name) {
        if (name == null) return NONE;
        for (HunterRole r : values()) {
            if (r.serialName.equalsIgnoreCase(name) || r.name().equalsIgnoreCase(name)) return r;
        }
        return NONE;
    }

    /** Roles que el jugador puede elegir (excluye NONE). */
    public static HunterRole[] selectable() {
        return new HunterRole[] { HUNTER, OUTLAW, TREASURE, BOUNTY, MEDIC, SEEKER };
    }
}
