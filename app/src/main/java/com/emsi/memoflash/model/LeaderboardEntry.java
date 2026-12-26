/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : LeaderboardEntry.java
 * Description : Entrée du classement distant récupérée via Volley
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

public class LeaderboardEntry {

    private final int rang;
    private final String clientId;
    private final String pseudo;
    private final String avatar;
    private final int scoreTotal;
    private final int totalEtoiles;
    private final int meilleurScore;
    private final int nbParties;
    private final int serieJours;

    public LeaderboardEntry(int rang, String clientId, String pseudo, String avatar,
                            int scoreTotal, int totalEtoiles, int meilleurScore,
                            int nbParties, int serieJours) {
        this.rang = rang;
        this.clientId = clientId;
        this.pseudo = pseudo;
        this.avatar = avatar;
        this.scoreTotal = scoreTotal;
        this.totalEtoiles = totalEtoiles;
        this.meilleurScore = meilleurScore;
        this.nbParties = nbParties;
        this.serieJours = serieJours;
    }

    public int getRang() { return rang; }
    public String getClientId() { return clientId; }
    public String getPseudo() { return pseudo; }
    public String getAvatar() { return avatar; }
    public int getScoreTotal() { return scoreTotal; }
    public int getTotalEtoiles() { return totalEtoiles; }
    public int getMeilleurScore() { return meilleurScore; }
    public int getNbParties() { return nbParties; }
    public int getSerieJours() { return serieJours; }
}
