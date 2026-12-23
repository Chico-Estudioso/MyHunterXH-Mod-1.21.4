package com.myhunterxh.client.pose;

/** Huesos del jugador que mueven las animaciones de {@code player_animations/}. La cintura arrastra cabeza, tronco y brazos. */
public enum PoseBone {
    ROOT("root"),
    WAIST("waist"),
    HEAD("head"),
    BODY("body"),
    RIGHT_ARM("right_arm"),
    LEFT_ARM("left_arm"),
    RIGHT_LEG("right_leg"),
    LEFT_LEG("left_leg");

    public final String id;

    PoseBone(String id) { this.id = id; }

    /** El hueso del otro lado, para los zurdos. */
    public PoseBone mirrored() {
        return switch (this) {
            case RIGHT_ARM -> LEFT_ARM;
            case LEFT_ARM -> RIGHT_ARM;
            case RIGHT_LEG -> LEFT_LEG;
            case LEFT_LEG -> RIGHT_LEG;
            default -> this;
        };
    }
}
