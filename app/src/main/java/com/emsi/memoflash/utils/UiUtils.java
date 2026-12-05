/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : UiUtils.java
 * Description : Fonctions utilitaires d'affichage (étoiles, durées, thème)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.utils;

import androidx.appcompat.app.AppCompatDelegate;

import com.emsi.memoflash.model.Parametres;

import java.util.Locale;

public final class UiUtils {

    private UiUtils() { }

    /** Représente un nombre d'étoiles (0 à 3) sous forme de texte : ★★☆ */
    public static String etoiles(int nb) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) sb.append(i < nb ? '★' : '☆');
        return sb.toString();
    }

    public static String duree(int secondes) {
        return String.format(Locale.FRANCE, "%02d:%02d", secondes / 60, secondes % 60);
    }

    /** Applique le thème clair / sombre choisi dans les paramètres. */
    public static void appliquerTheme(int theme) {
        switch (theme) {
            case Parametres.THEME_SOMBRE:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case Parametres.THEME_SYSTEME:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }
}
