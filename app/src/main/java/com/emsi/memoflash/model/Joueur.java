/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : Joueur.java
 * Description : Profil du joueur (pseudo, avatar, série de jours, identifiant de synchronisation)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.model;

import java.util.UUID;

public class Joueur {

    private final String remoteId;
    private String pseudo;
    private String avatar;
    private final long dateCreation;
    private long dateNaissance;
    private int serieJours;
    private long dernierDefiJour; // epoch day UTC, -1 si aucun défi réussi

    public Joueur(String pseudo, String avatar, long dateNaissance) {
        this(UUID.randomUUID().toString(), pseudo, avatar,
                System.currentTimeMillis(), dateNaissance, 0, -1L);
    }

    public Joueur(String remoteId, String pseudo, String avatar, long dateCreation,
                  long dateNaissance, int serieJours, long dernierDefiJour) {
        this.remoteId = remoteId;
        this.pseudo = pseudo;
        this.avatar = avatar;
        this.dateCreation = dateCreation;
        this.dateNaissance = dateNaissance;
        this.serieJours = serieJours;
        this.dernierDefiJour = dernierDefiJour;
    }

    public String getRemoteId() { return remoteId; }
    public String getPseudo() { return pseudo; }
    public void setPseudo(String pseudo) { this.pseudo = pseudo; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public long getDateCreation() { return dateCreation; }
    public long getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(long dateNaissance) { this.dateNaissance = dateNaissance; }
    public int getSerieJours() { return serieJours; }
    public void setSerieJours(int serieJours) { this.serieJours = serieJours; }
    public long getDernierDefiJour() { return dernierDefiJour; }
    public void setDernierDefiJour(long dernierDefiJour) { this.dernierDefiJour = dernierDefiJour; }
}
