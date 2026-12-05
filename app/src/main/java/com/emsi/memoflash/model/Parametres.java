/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Parametres.java
 * Description : Préférences de l'utilisateur (son, vibration, langue, thème, rappel)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

public class Parametres {

    public static final int THEME_CLAIR = 0;
    public static final int THEME_SOMBRE = 1;
    public static final int THEME_SYSTEME = 2;

    public boolean son = true;
    public boolean vibration = true;
    public int langue = 0;           // 0 = FR, 1 = EN, 2 = AR
    public int theme = THEME_CLAIR;
    public boolean modeDaltonien = true;
    public boolean rappelActif = false;
    public int rappelHeure = 19;
    public int rappelMinute = 0;
}
