/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MoteurSequence.java
 * Description : Moteur du mini-jeu Séquence lumineuse (mémoire de travail)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.game;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Niveau;

public class MoteurSequence extends MoteurJeu {

    private static final int NB_MANCHES = 3;
    private static final int[] COULEURS = {R.color.pad_rouge, R.color.pad_bleu, R.color.pad_vert, R.color.pad_jaune};
    /** Symboles affichés en plus des couleurs (mode daltonien). */
    private static final String[] SYMBOLES = {"●", "▲", "■", "★"};

    private final TextView[] pastilles = new TextView[4];
    private int manche;
    private int[] sequence;
    private int position;

    MoteurSequence(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        super(ctx, plateau, niveau, ecouteur);
    }

    @Override
    public void demarrer(@Nullable Bundle etat) {
        manche = etat != null ? etat.getInt("sequence_manche", 0) : 0;
        final boolean daltonien = DataRepository.getParametres().modeDaltonien;
        creerGrille(2, 2, index -> {
            TextView pastille = new TextView(ctx);
            pastille.setGravity(Gravity.CENTER);
            pastille.setTextSize(36);
            pastille.setTextColor(ctx.getColor(R.color.blanc));
            pastille.setText(daltonien ? SYMBOLES[index] : "");
            pastille.setBackgroundResource(R.drawable.bg_pastille);
            pastille.setBackgroundTintList(ColorStateList.valueOf(ctx.getColor(COULEURS[index])));
            pastille.setOnClickListener(v -> clic(index));
            pastilles[index] = pastille;
            allumer(index, false);
            return pastille;
        });
        nouvelleManche();
    }

    private void nouvelleManche() {
        int longueur = Math.min(12, niveau.getNbElements() + manche);
        sequence = new int[longueur];
        for (int i = 0; i < longueur; i++) sequence[i] = random.nextInt(4);
        jouerSequence();
    }

    private void jouerSequence() {
        saisieActive = false;
        position = 0;
        ecouteur.onConsigne(ctx.getString(R.string.consigne_sequence_regardez, manche + 1, NB_MANCHES));
        int delai = 700;
        int duree = niveau.getDureeAffichage();
        for (final int pastille : sequence) {
            handler.postDelayed(() -> allumer(pastille, true), delai);
            handler.postDelayed(() -> allumer(pastille, false), delai + duree);
            delai += duree + 200;
        }
        handler.postDelayed(() -> {
            saisieActive = true;
            ecouteur.onConsigne(ctx.getString(R.string.consigne_sequence_a_vous));
        }, delai);
    }

    private void allumer(int index, boolean allume) {
        pastilles[index].setAlpha(allume ? 1f : 0.35f);
        pastilles[index].setScaleX(allume ? 1.06f : 1f);
        pastilles[index].setScaleY(allume ? 1.06f : 1f);
    }

    private void clic(int index) {
        if (!saisieActive) return;
        allumer(index, true);
        handler.postDelayed(() -> allumer(index, false), 180);
        if (sequence[position] == index) {
            position++;
            if (position == sequence.length) {
                saisieActive = false;
                ecouteur.onReussite();
                manche++;
                if (manche >= NB_MANCHES) {
                    ecouteur.onGagne();
                } else {
                    handler.postDelayed(this::nouvelleManche, 900);
                }
            }
        } else {
            saisieActive = false;
            if (ecouteur.onErreur()) {
                ecouteur.onConsigne(ctx.getString(R.string.consigne_erreur_rejouer));
                handler.postDelayed(this::jouerSequence, 1200);
            }
        }
    }

    @Override
    public void pause() {
        super.pause();
        for (int i = 0; i < 4; i++) if (pastilles[i] != null) allumer(i, false);
    }

    @Override
    public void reprendre() {
        if (sequence == null) nouvelleManche();
        else jouerSequence();
    }

    @Override
    public void sauvegarder(Bundle out) {
        out.putInt("sequence_manche", manche);
    }
}
