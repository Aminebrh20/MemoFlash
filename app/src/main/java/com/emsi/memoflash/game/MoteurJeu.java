/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MoteurJeu.java
 * Description : Classe abstraite du moteur de jeu : génère le plateau et vérifie les réponses
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.game;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TableLayout;
import android.widget.TableRow;

import androidx.annotation.Nullable;

import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Niveau;

import java.util.Random;

public abstract class MoteurJeu {

    /** Échanges entre le moteur et l'écran de partie (GameActivity). */
    public interface Ecouteur {
        void onReussite();

        /** @return true si la partie continue, false si elle est terminée (3e erreur). */
        boolean onErreur();

        void onGagne();

        void onConsigne(String consigne);
    }

    /** Fabrique d'une cellule de grille à partir de son index. */
    protected interface FabriqueCellule {
        View creer(int index);
    }

    protected final Context ctx;
    protected final FrameLayout plateau;
    protected final Niveau niveau;
    protected final Ecouteur ecouteur;
    protected final Handler handler = new Handler(Looper.getMainLooper());
    protected final Random random = new Random();
    protected boolean saisieActive;

    protected MoteurJeu(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        this.ctx = ctx;
        this.plateau = plateau;
        this.niveau = niveau;
        this.ecouteur = ecouteur;
    }

    public static MoteurJeu creer(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        switch (niveau.getMiniJeuId()) {
            case MiniJeu.PAIRES:
                return new MoteurPaires(ctx, plateau, niveau, ecouteur);
            case MiniJeu.SEQUENCE:
                return new MoteurSequence(ctx, plateau, niveau, ecouteur);
            case MiniJeu.GRILLE_FLASH:
                return new MoteurGrilleFlash(ctx, plateau, niveau, ecouteur);
            default:
                return new MoteurCouleurPiege(ctx, plateau, niveau, ecouteur);
        }
    }

    /** Construit le plateau ; etat != null lorsque l'activité est recréée (rotation). */
    public abstract void demarrer(@Nullable Bundle etat);

    public abstract void sauvegarder(Bundle out);

    /** Reprise après une pause : la manche en cours est rejouée. */
    public abstract void reprendre();

    public void pause() {
        handler.removeCallbacksAndMessages(null);
        saisieActive = false;
    }

    public void liberer() {
        handler.removeCallbacksAndMessages(null);
        saisieActive = false;
    }

    protected boolean estPaysage() {
        return ctx.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    protected int dp(int valeur) {
        return Math.round(valeur * ctx.getResources().getDisplayMetrics().density);
    }

    /** Construit une grille TableLayout qui occupe tout le plateau. */
    protected TableLayout creerGrille(int lignes, int colonnes, FabriqueCellule fabrique) {
        TableLayout table = new TableLayout(ctx);
        table.setStretchAllColumns(true);
        int marge = dp(lignes * colonnes > 20 ? 3 : 5);
        for (int l = 0; l < lignes; l++) {
            TableRow ligne = new TableRow(ctx);
            table.addView(ligne, new TableLayout.LayoutParams(
                    TableLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            for (int c = 0; c < colonnes; c++) {
                View cellule = fabrique.creer(l * colonnes + c);
                TableRow.LayoutParams lp = new TableRow.LayoutParams(0, TableRow.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(marge, marge, marge, marge);
                ligne.addView(cellule, lp);
            }
        }
        plateau.removeAllViews();
        plateau.addView(table, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return table;
    }
}
