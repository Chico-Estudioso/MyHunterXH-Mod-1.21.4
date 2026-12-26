package com.myhunterxh.nen.capability;

import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;

import java.util.Map;
import java.util.Set;

/**
 * Contrato de los datos de Nen de una entidad. Es deliberadamente agnostico del
 * tipo de entidad: vale igual para Player que para cualquier LivingEntity (NPC).
 * El cliente solo deberia leer estos datos (renderizado/HUD); la mutacion ocurre
 * en el servidor.
 */
public interface INenCapability {

    NenType getNenType();
    void setNenType(NenType type);

    boolean isNenUnlocked();
    void setNenUnlocked(boolean unlocked);

    /** Afinidad elemental (solo relevante para el Transmutador; NONE en el resto). */
    ElementAffinity getElementAffinity();
    void setElementAffinity(ElementAffinity affinity);

    boolean isNenActivated();
    void setNenActivated(boolean activated);

    NenTechnique getActiveTechnique();
    void setActiveTechnique(NenTechnique technique);

    float getCurrentAura();
    void setCurrentAura(float aura);

    float getMaxAura();
    void setMaxAura(float maxAura);

    /** Bonus permanente de aura maxima acumulado con Esencias de Nen (Fase 8). */
    float getBonusMaxAura();
    void setBonusMaxAura(float bonus);
    /** Anade bonus permanente de aura maxima, saturado en {@code cap}. Devuelve el total resultante. */
    float addBonusMaxAura(float amount, float cap);

    /** Talisman sintonizado (serialName del NenType al que pertenece), o "" si ninguno. */
    String getAttunedTalisman();
    void setAttunedTalisman(String talismanType);

    /** Reliquia de jefe sintonizada (id del jefe, p.ej. "meruem"), o "" si ninguna. */
    String getEquippedRelic();
    void setEquippedRelic(String bossId);

    /** Id de la Mau (触) equipada. "" = la Mau por defecto de tu tipo de Nen. */
    String getEquippedMau();
    void setEquippedMau(String mauId);
    /** Conjunto de Maus desbloqueadas (ids). La de tu tipo cuenta como desbloqueada siempre. */
    java.util.Set<String> getUnlockedMaus();
    void unlockMau(String mauId);

    /** Apps de Shu elegidas por categoria (key de ShuCategory -> id de ShuApp). Mutable. */
    Map<String, String> getShuApps();
    String getShuApp(String category);
    void setShuApp(String category, String appId);

    /** Maestria de Shu por categoria (usos acumulados). Mutable. */
    Map<String, Integer> getShuMastery();
    int getShuMastery(String category);
    /** Suma {@code amount} usos de maestria a la categoria; devuelve el total resultante. */
    int addShuMastery(String category, int amount);

    /** Hatsus creados por el jugador (id 'custom:N' -> definicion). Mutable. */
    Map<String, com.myhunterxh.hatsu.custom.CustomHatsuData> getCustomHatsus();
    com.myhunterxh.hatsu.custom.CustomHatsuData getCustomHatsu(String id);
    /** Guarda (o borra si {@code data} es null) la definicion de un Hatsu propio. */
    void setCustomHatsu(String id, com.myhunterxh.hatsu.custom.CustomHatsuData data);
    /** Slots de Hatsu propio desbloqueados (1..3). */
    int getCustomHatsuSlots();
    void setCustomHatsuSlots(int slots);

    int getHunterXP();
    void setHunterXP(int xp);
    /** Devuelve lo que ha ganado de verdad: quien ha renacido aprende más deprisa, y el ritmo del mundo también cuenta. */
    int addHunterXP(int amount);

    HunterRank getHunterRank();
    void setHunterRank(HunterRank rank);

    int getHunterLevel();
    void setHunterLevel(int level);

    int getHunterSpecialization();
    void setHunterSpecialization(int specialization);

    boolean isExamCompleted();
    void setExamCompleted(boolean completed);

    int getExamPhase();
    void setExamPhase(int phase);

    /** Ticks restantes de bloqueo de Nen (Colapso de Aura). 0 = puede usar Nen. */
    int getCollapseLockout();
    void setCollapseLockout(int ticks);

    /** Ticks restantes del buff de Ren (>0 = Ren activo, pool de aura aumentado). */
    int getRenActiveTicks();
    void setRenActiveTicks(int ticks);

    /** Ticks restantes de cooldown de Ren (>0 = no se puede reactivar). */
    int getRenCooldownTicks();
    void setRenCooldownTicks(int ticks);

    /** Mejor marca personal de Ren sostenido, en ticks (Prueba de Ren). */
    int getRenRecordTicks();
    void setRenRecordTicks(int ticks);

    /** Ticks restantes de cooldown de sparring (>0 = no puede iniciar otro duelo). */
    int getSparCooldownTicks();
    void setSparCooldownTicks(int ticks);

    // --- Logros de Nen (Capa D) ---
    /** Victorias de sparring acumuladas (metrica de logros). */
    int getSparWins();
    void addSparWins(int delta);
    void setSparWins(int value);
    /** XP de meditacion acumulada de por vida (metrica de logros). */
    int getMeditationXpTotal();
    void addMeditationXpTotal(int delta);
    void setMeditationXpTotal(int value);
    // --- Coliseo del Cielo (Capa F) ---
    /** Piso mas alto superado en el Coliseo del Cielo (0 = aun no ha competido). */
    int getArenaFloor();
    void setArenaFloor(int floor);
    void addArenaFloor(int delta);

    /** Ids de los logros de Nen ya completados. */
    java.util.Set<String> getCompletedAchievements();
    boolean isAchievementCompleted(String id);
    /** Marca un logro como completado. Devuelve true si no lo estaba ya. */
    boolean addCompletedAchievement(String id);

    /** True si el proximo golpe esta potenciado por Ko. */
    boolean isKoArmed();
    void setKoArmed(boolean armed);
    /** Aura que vuelve si el Ko armado se deshace sin pegar. Transitorio: no se guarda ni se sincroniza. */
    float getKoRefund();
    void setKoRefund(float aura);

    /** True si el jugador ya desbloqueo el Arbol de Hatsus (tras el examen + progreso). */
    boolean isHatsuTreeUnlocked();
    void setHatsuTreeUnlocked(boolean value);

    /** Ticks restantes de cooldown de Ko. */
    int getKoCooldownTicks();
    void setKoCooldownTicks(int ticks);

    /** True si En (percepcion de aura) esta activo. */
    boolean isEnActive();
    void setEnActive(boolean active);

    /** Ticks restantes de Gyo activo (>0 = revelando auras ocultas). */
    int getGyoActiveTicks();
    void setGyoActiveTicks(int ticks);

    /** Ticks restantes de cooldown de Gyo. */
    int getGyoCooldownTicks();
    void setGyoCooldownTicks(int ticks);

    Map<String, Integer> getAbilityUsage();
    int getAbilityUsage(String abilityId);
    void incrementAbilityUsage(String abilityId);

    /** Colección de cartas del jugador (cardId → cantidad), el contenido del Libro. */
    Map<String, Integer> getOwnedCards();
    int getCardCount(String cardId);
    void addCard(String cardId, int count);
    boolean consumeCard(String cardId, int count);

    /** Conjunto (mutable) de ids de tecnicas Hatsu aprendidas. */
    Set<String> getLearnedHatsu();
    boolean hasLearnedHatsu(String id);
    void learnHatsu(String id);

    /** Conjunto (mutable) de ids de bosses de Greed Island ya derrotados. */
    Set<String> getDefeatedBosses();
    boolean hasDefeatedBoss(String id);
    void markBossDefeated(String id);

    /** Ids de Hatsus-paraguas desbloqueados (rework de aprendizaje): al desbloquear el paraguas de un
     *  mentor se abre su sub-arbol de tecnicas. Mutable. */
    Set<String> getUnlockedUmbrellas();
    boolean hasUnlockedUmbrella(String umbrellaId);
    void unlockUmbrella(String umbrellaId);

    /** Nodos de <b>mejora</b> (skill-tree) comprados, por id (p. ej. "killua_lightning:dmg1"). Mutable. */
    Set<String> getLearnedUpgrades();
    boolean hasLearnedUpgrade(String upgradeId);
    void addLearnedUpgrade(String upgradeId);

    /** Misiones de confianza COMPLETADAS (clave = id del mentor para el desbloqueo, o
     *  "mentor:tecnica" para misiones de rama avanzada). Mutable. */
    Set<String> getCompletedTrust();
    boolean hasCompletedTrust(String key);
    void addCompletedTrust(String key);

    /** Lo hecho con cada instructor: lecciones, y qué queda hoy. Las reglas, en {@code mentor/Bonds}. */
    com.myhunterxh.mentor.BondState bonds();

    /** Contactos de jugadores del Teléfono (UUIDs en texto). Mutable. */
    Set<String> getPhoneContacts();
    void addPhoneContact(String uuid);

    /** Última técnica Hatsu lanzada por el jugador (para Nen Copy). Estado de sesión. */
    String getLastHatsu();
    void setLastHatsu(String id);

    /** Técnica "en dos tiempos" armada a la espera del segundo toque ("" = ninguna). Estado transitorio. */
    String getPrimedHatsu();
    void setPrimedHatsu(String id);
    /** Tick del servidor en el que expira la ventana del segundo toque (si no se lanza, entra en cooldown). */
    int getPrimedUntilTick();
    void setPrimedUntilTick(int tick);
    /** A quién se enganchó en el primer toque, o null si la técnica no depende de un objetivo. Transitorio. */
    java.util.UUID getPrimedTarget();
    void setPrimedTarget(java.util.UUID target);

    /** Mau "Puño certero" (Enhancer): hasta este tick, tus golpes a puño son críticos. Transitorio. */
    int getPunoCerteroUntilTick();
    void setPunoCerteroUntilTick(int tick);
    /** Mau "Manto elemental" (Transmuter): hasta este tick, represalias al ser golpeado. Transitorio. */
    int getMantoUntilTick();
    void setMantoUntilTick(int tick);

    /** Contactos de mentores del Teléfono (ids de mentor, p. ej. "gon"). Mutable. */
    Set<String> getMentorContacts();
    void addMentorContact(String mentorId);

    /** Lealtad con cada mentor (id -> puntos). */
    int getMentorLoyalty(String mentorId);
    void addMentorLoyalty(String mentorId, int amount);

    /** Ids de entidades del bestiario que el jugador ha descubierto (intel revelado). */
    Set<String> getBestiaryDiscovered();
    /** Marca una entidad como descubierta. Devuelve true si era nueva. */
    boolean discoverBestiary(String id);

    /** Cooldowns por tecnica Hatsu (id -> ticks restantes). Mapa mutable. */
    Map<String, Integer> getHatsuCooldowns();
    int getHatsuCooldown(String id);
    void setHatsuCooldown(String id, int ticks);

    /**
     * Estado de casteo en curso (canalizacion / tiempo de conjuro). Es transitorio (no se
     * serializa a NBT ni se sincroniza): el servidor es autoritativo y lo procesa cada tick; el
     * cliente pinta su propia barra. "" = no se esta casteando ninguna tecnica.
     */
    String getCastingHatsu();
    void setCastingHatsu(String id);
    /** Ticks transcurridos del casteo en curso. */
    int getCastProgress();
    void setCastProgress(int ticks);

    /**
     * Hatsus equipados en la barra de combate (lista ordenada de tamano fijo; "" = ranura
     * vacia). El indice 0..n-1 corresponde a las teclas 1..n de la barra de combate.
     */
    java.util.List<String> getEquippedHatsus();
    void setEquippedHatsus(java.util.List<String> ids);

    /** True si el jugador ha derrotado a Meruem en duelo (desbloquea sus tecnicas). */
    boolean isDefeatedMeruem();
    void setDefeatedMeruem(boolean defeated);

    /** Reputacion con la Asociacion de Cazadores (empieza en 0). */
    int getReputationAssociation();
    void setReputationAssociation(int value);
    void addReputationAssociation(int delta);

    /** Reputacion con la Mafia (empieza en -50, enemigo por defecto). */
    int getReputationMafia();
    void setReputationMafia(int value);
    void addReputationMafia(int delta);

    /** Reputacion con las Hormigas Quimera (empieza en -100). */
    int getReputationAnts();
    void setReputationAnts(int value);
    void addReputationAnts(int delta);

    // --- Misiones ---
    String getMissionType();
    void setMissionType(String type);
    String getMissionTarget();
    void setMissionTarget(String target);
    int getMissionRequired();
    void setMissionRequired(int n);
    int getMissionProgress();
    void setMissionProgress(int n);
    boolean isMissionGivesFragment();
    void setMissionGivesFragment(boolean b);
    boolean hasMission();

    int getStarFragments();
    void setStarFragments(int n);
    void addStarFragments(int delta);

    // --- Moneda (Jenny) ---
    int getJenny();
    void setJenny(int amount);
    void addJenny(int delta);

    // --- Estadísticas ---
    int getMissionsCompleted();
    void setMissionsCompleted(int n);
    void addMissionsCompleted(int delta);

    // --- Rol de cazador y prestigio (Fase 6) ---
    /** Rol (trabajo extra) elegido tras el examen. NONE = aun no elegido. */
    com.myhunterxh.nen.HunterRole getHunterRole();
    void setHunterRole(com.myhunterxh.nen.HunterRole role);

    /** Prestigio acumulado en un rol concreto. */
    int getRolePrestige(com.myhunterxh.nen.HunterRole role);
    void setRolePrestige(com.myhunterxh.nen.HunterRole role, int value);
    void addRolePrestige(com.myhunterxh.nen.HunterRole role, int delta);
    /** Prestigio del rol actualmente activo (0 si NONE). */
    int getActiveRolePrestige();

    /**
     * Recompensa por la cabeza del Forajido (Outlaw): "calor" volátil que sube al matar
     * jugadores/NPCs y decae con el tiempo. Escala su daño y velocidad; si otro jugador
     * lo abate, reclama la recompensa como Jenny. 0 = sin recompensa activa.
     */
    int getOutlawBounty();
    void setOutlawBounty(int value);
    void addOutlawBounty(int delta);

    /**
     * XP de la reserva "por dano de Nen" ya consumida (anti-farm). 0 = reserva llena.
     * Disponible = cap_config - este valor; sube al ganar XP por dano y baja al rellenarse.
     */
    int getNenXpSpent();
    void setNenXpSpent(int value);
    void addNenXpSpent(int delta);

    /** Dia de juego (level.getDayTime()/24000) en que se contabilizo la meditacion. */
    long getMeditationDay();
    void setMeditationDay(long day);
    /** XP de meditacion ganada en el dia actual (tope diario anti-AFK). */
    int getMeditationXpToday();
    void setMeditationXpToday(int value);
    void addMeditationXpToday(int delta);

    // --- Creación de personaje (Fase 6) ---
    /** Clan/apellido elegido en la creación de personaje. NONE = sin elegir. */
    com.myhunterxh.nen.HunterClan getHunterClan();
    void setHunterClan(com.myhunterxh.nen.HunterClan clan);

    /** Tipo de Nen hacia el que inclinó el test de personalidad (orientativo, no asigna). */
    com.myhunterxh.nen.NenType getPersonalityLeaning();
    void setPersonalityLeaning(com.myhunterxh.nen.NenType type);

    /** True si el jugador ya completó la creación de personaje (no se repite). */
    boolean isCharacterCreated();
    void setCharacterCreated(boolean created);

    /**
     * Etapa de la historia principal (Fase 10). 0 = aún no iniciada; sube con el progreso
     * (Gon la comprueba al ser llamado desde el Teléfono). Independiente de si el jugador
     * siguió o no la cinemática de introducción.
     */
    int getStoryStage();
    void setStoryStage(int stage);

    /** Capítulo del arco 2 (id de {@code UnderworldChapter}). Vacío = partida anterior a los capítulos. */
    String getStoryChapter();
    void setStoryChapter(String chapter);

    /** Contador propio del capítulo (encargos hechos, premio pendiente...). Vuelve a 0 al cambiar de capítulo. */
    int getStoryProgress();
    void setStoryProgress(int value);

    /** Con quién acabó el talismán: id de {@code UnderworldEnding}, o vacío si aún no se ha elegido. */
    String getStoryChoice();
    void setStoryChoice(String choice);

    /** Lo que se le respondió a la Voz de la isla al entrar por primera vez en Pórpora, o "" si aún no se ha entrado. */
    String getIslandAnswer();
    void setIslandAnswer(String answer);

    /** Mejor resultado en el entrenamiento de una zona de la isla: 0 ninguno, 1 bronce, 2 plata, 3 oro. */
    int getTrainingBest(String zone);
    void setTrainingBest(String zone, int grade);

    /** Día de juego en que se cobró por última vez ese entrenamiento, o -1. */
    long getTrainingDay(String zone);
    void setTrainingDay(String zone, long day);

    // --- Atributos del Cazador ---
    /** Esfuerzo acumulado entrenando el atributo. Lo entrenado (0-60) se deriva de aquí. */
    int getAttributeEffort(com.myhunterxh.nen.HunterAttribute attribute);
    void setAttributeEffort(com.myhunterxh.nen.HunterAttribute attribute, int value);

    /** Esfuerzo ganado hoy (tope diario anti-farmeo) y el día de juego al que corresponde. */
    int getAttributeEffortToday(com.myhunterxh.nen.HunterAttribute attribute);
    void setAttributeEffortToday(com.myhunterxh.nen.HunterAttribute attribute, int value);
    long getAttributeDay();
    void setAttributeDay(long day);

    /** Puntos que el jugador ha puesto en el atributo (0-40). */
    int getAttributePoints(com.myhunterxh.nen.HunterAttribute attribute);
    void setAttributePoints(com.myhunterxh.nen.HunterAttribute attribute, int value);

    /** Puntos ganados en total, gastados o no. */
    int getAttributePointsEarned();
    void setAttributePointsEarned(int value);

    // --- Renacer ---

    /** Habilidad nata y todo lo que queda al renacer. */
    com.myhunterxh.nen.innate.InnateState innate();

    // --- Caza ---

    /** Cuaderno de caza: estudios de cada especie e instintos. */
    com.myhunterxh.hunt.HuntState hunt();

    // --- Prestigio ---

    /** Lo ganado renaciendo: ofrendas y Equipo del Cazador. */
    com.myhunterxh.prestige.PrestigeState prestige();

    /** El tercer acto: la expedición al Continente Oscuro. */
    com.myhunterxh.expedition.ExpeditionState expedition();

    /** Lo que lleva hecho en el Sin Nombre. */
    com.myhunterxh.nameless.NamelessState nameless();

    /** Con qué bestia de Nen se funde y cómo se llevan. */
    com.myhunterxh.fusion.FusionState fusion();

    /** Su túnica, sus pegatinas y lo que ha decidido no enseñar. */
    com.myhunterxh.robe.RobeState robe();

    /** Lo que lleva hecho para sus pruebas de estrella en esta vida. */
    com.myhunterxh.nen.StarState stars();

    /** Su sitio en el Coliseo: si ya ha estado, a dónde vuelve y cuándo puede ir otra vez. */
    com.myhunterxh.coliseum.ColiseumPass coliseum();

    /** Lo que se dice de él estos días y cuándo le toca el próximo suceso. */
    com.myhunterxh.happening.Talk talk();

    /** Lo último que le han dicho en la historia. */
    com.myhunterxh.story.SpeechLog speech();

    /** Los gestos de agachado y clic derecho que ha apagado (bits de {@link com.myhunterxh.nen.QuickUse}). */
    int getQuickOff();
    void setQuickOff(int bits);

    /** El color con el que se ve su aura: el de su tipo o, si se ha puesto otro, ese. */
    default int auraColor() {
        com.myhunterxh.nameless.Tint tint = com.myhunterxh.nameless.Tint.byId(nameless().tint());
        return tint == null || getNenType() == NenType.UNKNOWN ? getNenType().getColor() : tint.color;
    }

    // --- Utilidades de aura ---

    /** Anade aura saturando entre 0 y maxAura. Devuelve el aura resultante. */
    float addAura(float amount);

    /**
     * Intenta consumir {@code amount}. Si {@code allowNegative} es false y no hay
     * suficiente aura, no consume nada y devuelve false.
     */
    boolean consumeAura(float amount, boolean allowNegative);

    /** Copia profunda de todos los campos desde otra capability (respawn/clon). */
    void copyFrom(INenCapability other);
}
