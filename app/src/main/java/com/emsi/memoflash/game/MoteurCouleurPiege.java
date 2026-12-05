/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MoteurCouleurPiege.java
 * Description : Moteur du mini-jeu Couleur piège (attention sélective)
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
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TableLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.model.Niveau;

public class MoteurCouleurPiege extends MoteurJeu {

    private static final int[] COULEURS = {R.color.pad_rouge, R.color.pad_bleu, R.color.pad_vert, R.color.pad_jaune};

    private String[] noms;
    private final Button[] boutons = new Button[4];
    private TextView tvMot;
    private TextView tvMode;
    private int cible;

    MoteurCouleurPiege(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        super(ctx, plateau, niveau, ecouteur);
    }

    @Override
    public void demarrer(@Nullable Bundle etat) {
        noms = ctx.getResources().getStringArray(R.array.noms_couleurs);
        View vue = LayoutInflater.from(ctx).inflate(R.layout.plateau_couleur_piege, plateau, false);
        tvMot = vue.findViewById(R.id.tvMotCouleur);
        tvMode = vue.findViewById(R.id.tvModeConsigne);
        TableLayout table = vue.findViewById(R.id.tableBoutonsCouleurs);
        int[] ids = {R.id.btnCouleur0, R.id.btnCouleur1, R.id.btnCouleur2, R.id.btnCouleur3};
        for (int i = 0; i < 4; i++) {
            final int index = i;
            boutons[i] = table.findViewById(ids[i]);
            boutons[i].setText(noms[i]);
            boutons[i].setBackgroundTintList(ColorStateList.valueOf(ctx.getColor(COULEURS[i])));
            boutons[i].setTextColor(ctx.getColor(i == 3 ? R.color.texte_principal_clair : R.color.blanc));
            boutons[i].setOnClickListener(v -> clic(index));
        }
        plateau.removeAllViews();
        plateau.addView(vue);
        tvMot.setGravity(Gravity.CENTER);
        ecouteur.onConsigne(ctx.getString(R.string.consigne_couleur));
        saisieActive = true;
        nouveauStimulus();
    }

    private void nouveauStimulus() {
        int mot = random.nextInt(4);
        int encre;
        do {
            encre = random.nextInt(4);
        } while (encre == mot);
        boolean inverse = niveau.getNumero() >= 5 && random.nextInt(10) < 3;
        tvMot.setText(noms[mot]);
        tvMot.setTextColor(ctx.getColor(COULEURS[encre]));
        tvMode.setText(inverse ? R.string.couleur_mode_mot : R.string.couleur_mode_encre);
        tvMode.setBackgroundResource(inverse ? R.drawable.bg_badge_alerte : R.drawable.bg_badge_info);
        cible = inverse ? mot : encre;
    }

    private void clic(int index) {
        if (!saisieActive) return;
        if (index == cible) {
            ecouteur.onReussite();
        } else if (!ecouteur.onErreur()) {
            return;
        }
        nouveauStimulus();
    }

    @Override
    public void pause() {
        super.pause();
        if (tvMot != null) tvMot.setText("");
    }

    @Override
    public void reprendre() {
        saisieActive = true;
        nouveauStimulus();
    }

    @Override
    public void sauvegarder(Bundle out) {
        // Aucun état propre : le temps et le score sont sauvegardés par GameActivity
    }
}
