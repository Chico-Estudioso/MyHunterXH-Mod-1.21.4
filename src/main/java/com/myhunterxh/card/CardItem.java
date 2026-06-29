package com.myhunterxh.card;

/**
 * Implementado por los items físicos que representan una carta depositable en el Libro. Permite el
 * depósito masivo (shift+clic en el Libro) sin conocer cada tipo concreto.
 */
public interface CardItem {

    /** Id de carta que deposita este item, o {@code null} si no es depositable (p.ej. carta en blanco). */
    String cardId();
}
