/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Constants.java
 * Description : Clés des données transmises entre activités avec putExtra()
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.utils;

public final class Constants {

    private Constants() { }

    public static final String EXTRA_PSEUDO = "extra_pseudo";
    public static final String EXTRA_MINI_JEU = "extra_mini_jeu";
    public static final String EXTRA_NIVEAU = "extra_niveau";
    public static final String EXTRA_DEFI = "extra_defi";
    public static final String EXTRA_SCORE = "extra_score";
    public static final String EXTRA_REUSSITES = "extra_reussites";
    public static final String EXTRA_ERREURS = "extra_erreurs";
    public static final String EXTRA_DUREE = "extra_duree";
    public static final String EXTRA_RESTANT = "extra_restant";
    public static final String EXTRA_TERMINEE = "extra_terminee";
    public static final String EXTRA_FILTRE_JEU = "extra_filtre_jeu";

    /** Avatars proposés à la création du profil. */
    public static final String[] AVATARS = {"🦊", "🐼", "🐯", "🦉", "🐬", "🐙", "🦄", "🐢"};
}
