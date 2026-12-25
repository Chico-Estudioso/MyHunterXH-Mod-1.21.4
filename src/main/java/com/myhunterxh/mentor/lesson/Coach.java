package com.myhunterxh.mentor.lesson;

/** Quien puede estar delante en una lección: un instructor, o alguien de tu clan a quien enseñas tú. */
public interface Coach {

    /** La lección en la que está, o null al acabar. */
    void setLesson(Lesson lesson);

    /** Se convierte en una silueta suya para una lección: se parece a {@code real}, pero ni se guarda ni hace nada. */
    void makeShade(Lesson of, com.myhunterxh.entity.AbstractNenNpc real);

    /** Ocupado con otra cosa. */
    boolean isBusy();
}
