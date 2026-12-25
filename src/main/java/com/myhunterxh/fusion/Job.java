package com.myhunterxh.fusion;

/** Algo que sigue en marcha después de pulsar: un remolino, un tentáculo escondido, una llama que vuela. */
@FunctionalInterface
public interface Job {

    /** Un tick, contando desde 0. False: se acabó. */
    boolean tick(int t);

    /** Se acaba, sea porque ha terminado o porque os habéis separado. */
    default void close() {}
}
