/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Joueur.java
 * Description : Profil local du joueur (pseudo, avatar, série de jours)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

public class Joueur {

    private String pseudo;
    private String avatar;
    private final long dateCreation;
    private long dateNaissance;
    private int serieJours;

    public Joueur(String pseudo, String avatar, long dateNaissance) {
        this.pseudo = pseudo;
        this.avatar = avatar;
        this.dateNaissance = dateNaissance;
        this.dateCreation = System.currentTimeMillis();
        this.serieJours = 1;
    }

    public String getPseudo() { return pseudo; }
    public void setPseudo(String pseudo) { this.pseudo = pseudo; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public long getDateCreation() { return dateCreation; }
    public long getDateNaissance() { return dateNaissance; }
    public int getSerieJours() { return serieJours; }
    public void setSerieJours(int serieJours) { this.serieJours = serieJours; }
}
