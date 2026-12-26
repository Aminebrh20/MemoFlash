/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : ApiCallback.java
 * Description : Callback générique pour les réponses asynchrones Volley
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.network;

public interface ApiCallback<T> {
    void onSuccess(T result);
    void onError(String message, int statusCode);
}
