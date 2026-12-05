/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Partie.java
 * Description : Trace d'une partie jouée : score, erreurs, durée, étoiles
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

public class Partie {

    private final int id;
    private final int miniJeuId;
    private final int niveau;
    private final long date;
    private final int score;
    private final int reussites;
    private final int erreurs;
    private final int duree;      // en secondes
    private final int etoiles;    // 0 à 3
    private final boolean terminee;

    public Partie(int id, int miniJeuId, int niveau, long date, int score, int reussites,
                  int erreurs, int duree, int etoiles, boolean terminee) {
        this.id = id;
        this.miniJeuId = miniJeuId;
        this.niveau = niveau;
        this.date = date;
        this.score = score;
        this.reussites = reussites;
        this.erreurs = erreurs;
        this.duree = duree;
        this.etoiles = etoiles;
        this.terminee = terminee;
    }

    /**
     * Score = (100 × réussites − 25 × erreurs + bonusTemps) × (1 + 0,1 × (niveau − 1))
     * avec bonusTemps = 2 points par seconde restante.
     */
    public static int calculerScore(int reussites, int erreurs, int secondesRestantes, int niveau) {
        double brut = 100.0 * reussites - 25.0 * erreurs + 2.0 * secondesRestantes;
        return (int) Math.max(0, Math.round(brut * (1 + 0.1 * (niveau - 1))));
    }

    /** Étoiles selon le pourcentage de bonnes réponses : 50 % → 1, 75 % → 2, 95 % → 3. */
    public static int calculerEtoiles(int reussites, int erreurs) {
        int total = reussites + erreurs;
        if (total == 0) return 0;
        double precision = 100.0 * reussites / total;
        if (precision >= 95) return 3;
        if (precision >= 75) return 2;
        if (precision >= 50) return 1;
        return 0;
    }

    public int getId() { return id; }
    public int getMiniJeuId() { return miniJeuId; }
    public int getNiveau() { return niveau; }
    public long getDate() { return date; }
    public int getScore() { return score; }
    public int getReussites() { return reussites; }
    public int getErreurs() { return erreurs; }
    public int getDuree() { return duree; }
    public int getEtoiles() { return etoiles; }
    public boolean isTerminee() { return terminee; }

    public int getPrecision() {
        int total = reussites + erreurs;
        return total == 0 ? 0 : Math.round(100f * reussites / total);
    }

    public String getDateFormatee() {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(new Date(date));
    }

    public String getDureeFormatee() {
        return String.format(Locale.FRANCE, "%02d:%02d", duree / 60, duree % 60);
    }
}
