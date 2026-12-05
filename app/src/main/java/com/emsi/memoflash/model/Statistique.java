/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Statistique.java
 * Description : Données cumulées (meilleur score, nombre de parties, précision, temps total)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

import java.util.List;

public class Statistique {

    public int meilleurScore;
    public int nbParties;
    public float precisionMoy;
    public int tempsTotal; // en secondes

    public static Statistique calculer(List<Partie> parties) {
        Statistique s = new Statistique();
        int sommePrecision = 0;
        for (Partie p : parties) {
            s.nbParties++;
            s.meilleurScore = Math.max(s.meilleurScore, p.getScore());
            s.tempsTotal += p.getDuree();
            sommePrecision += p.getPrecision();
        }
        s.precisionMoy = s.nbParties == 0 ? 0 : (float) sommePrecision / s.nbParties;
        return s;
    }
}
