/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Badge.java
 * Description : Récompense débloquée lorsque sa condition est remplie
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Badge {

    private final int id;
    private final String nom;
    private final String condition;
    private final String icone;
    private long dateObtention; // 0 = non obtenu

    public Badge(int id, String nom, String condition, String icone, long dateObtention) {
        this.id = id;
        this.nom = nom;
        this.condition = condition;
        this.icone = icone;
        this.dateObtention = dateObtention;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getCondition() { return condition; }
    public String getIcone() { return icone; }
    public long getDateObtention() { return dateObtention; }
    public void setDateObtention(long dateObtention) { this.dateObtention = dateObtention; }
    public boolean isObtenu() { return dateObtention > 0; }
    public void obtenir() { if (!isObtenu()) dateObtention = System.currentTimeMillis(); }
    public void retirer() { dateObtention = 0; }

    public String getDateFormatee() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(dateObtention));
    }
}
