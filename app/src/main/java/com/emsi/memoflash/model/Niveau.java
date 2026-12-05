/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Niveau.java
 * Description : Configuration d'un niveau (taille de grille, nombre d'éléments, temps limite)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

public class Niveau {

    private static final int[] PAIRES_LIGNES = {3, 4, 4, 4, 5, 5, 6, 6, 6, 6};
    private static final int[] PAIRES_COLONNES = {2, 3, 3, 4, 4, 4, 4, 5, 6, 6};

    private final int miniJeuId;
    private final int numero;
    private final int lignes;
    private final int colonnes;
    private final int nbElements;
    private final int tempsLimite;   // en secondes
    private final int dureeAffichage; // en millisecondes

    private Niveau(int miniJeuId, int numero, int lignes, int colonnes,
                   int nbElements, int tempsLimite, int dureeAffichage) {
        this.miniJeuId = miniJeuId;
        this.numero = numero;
        this.lignes = lignes;
        this.colonnes = colonnes;
        this.nbElements = nbElements;
        this.tempsLimite = tempsLimite;
        this.dureeAffichage = dureeAffichage;
    }

    /** Fabrique la configuration d'un niveau (1 à 10) pour un mini-jeu donné. */
    public static Niveau pour(int miniJeuId, int numero) {
        int n = Math.max(1, Math.min(MiniJeu.NB_NIVEAUX, numero));
        switch (miniJeuId) {
            case MiniJeu.PAIRES: {
                int l = PAIRES_LIGNES[n - 1];
                int c = PAIRES_COLONNES[n - 1];
                return new Niveau(miniJeuId, n, l, c, l * c / 2,
                        40 + l * c * 3 - n * 2, 1500 + l * c * 60);
            }
            case MiniJeu.SEQUENCE:
                // Séquence de 3 à 12 éléments, affichage de plus en plus rapide
                return new Niveau(miniJeuId, n, 2, 2, 2 + n,
                        60 + n * 6, Math.max(250, 650 - n * 40));
            case MiniJeu.GRILLE_FLASH: {
                int taille = 3 + (n - 1) / 3;            // 3x3 à 6x6
                int cases = 3 + (n - 1) * 7 / 9;         // 3 à 10 cases
                return new Niveau(miniJeuId, n, taille, taille, cases,
                        60 + n * 5, Math.max(800, 2000 - (n - 1) * 120));
            }
            default: // COULEUR_PIEGE : durée de 30 à 60 s
                return new Niveau(miniJeuId, n, 2, 2, 4,
                        30 + (n - 1) * 30 / 9, 0);
        }
    }

    public int getMiniJeuId() { return miniJeuId; }
    public int getNumero() { return numero; }
    public int getLignes() { return lignes; }
    public int getColonnes() { return colonnes; }
    public int getNbElements() { return nbElements; }
    public int getTempsLimite() { return tempsLimite; }
    public int getDureeAffichage() { return dureeAffichage; }
}
