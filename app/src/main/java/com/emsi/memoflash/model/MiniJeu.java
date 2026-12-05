/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MiniJeu.java
 * Description : Modèle d'un mini-jeu (Paires, Séquence lumineuse, Grille flash, Couleur piège)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

public class MiniJeu {

    public static final int PAIRES = 0;
    public static final int SEQUENCE = 1;
    public static final int GRILLE_FLASH = 2;
    public static final int COULEUR_PIEGE = 3;

    public static final int NB_NIVEAUX = 10;

    private final int id;
    private final String nom;
    private final String capacite;
    private final String description;
    private final String regles;
    private final String icone;
    private final int couleurRes;

    public MiniJeu(int id, String nom, String capacite, String description,
                   String regles, String icone, int couleurRes) {
        this.id = id;
        this.nom = nom;
        this.capacite = capacite;
        this.description = description;
        this.regles = regles;
        this.icone = icone;
        this.couleurRes = couleurRes;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getCapacite() { return capacite; }
    public String getDescription() { return description; }
    public String getRegles() { return regles; }
    public String getIcone() { return icone; }
    public int getCouleurRes() { return couleurRes; }

    /** Seules la Séquence lumineuse et la Grille flash s'arrêtent à la 3e erreur. */
    public boolean limiteErreurs() {
        return id == SEQUENCE || id == GRILLE_FLASH;
    }

    @Override
    public String toString() {
        return nom;
    }
}
