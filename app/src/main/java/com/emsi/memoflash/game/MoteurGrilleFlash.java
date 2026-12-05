/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MoteurGrilleFlash.java
 * Description : Moteur du mini-jeu Grille flash (mémoire spatiale)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.game;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.model.Niveau;

import java.util.Arrays;

public class MoteurGrilleFlash extends MoteurJeu {

    private static final int NB_MANCHES = 3;

    private TextView[] cases;
    private boolean[] allumees;
    private boolean[] trouvees;
    private boolean[] ratees;
    private int manche;
    private int nbTrouvees;

    MoteurGrilleFlash(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        super(ctx, plateau, niveau, ecouteur);
    }

    @Override
    public void demarrer(@Nullable Bundle etat) {
        manche = etat != null ? etat.getInt("grille_manche", 0) : 0;
        int taille = niveau.getLignes();
        int n = taille * taille;
        cases = new TextView[n];
        allumees = new boolean[n];
        trouvees = new boolean[n];
        ratees = new boolean[n];
        creerGrille(taille, taille, index -> {
            TextView c = new TextView(ctx);
            c.setGravity(Gravity.CENTER);
            c.setTextSize(22);
            c.setTextColor(ctx.getColor(R.color.blanc));
            c.setOnClickListener(v -> clic(index));
            cases[index] = c;
            return c;
        });
        nouvelleManche();
    }

    private void nouvelleManche() {
        saisieActive = false;
        Arrays.fill(allumees, false);
        Arrays.fill(trouvees, false);
        Arrays.fill(ratees, false);
        nbTrouvees = 0;
        int places = 0;
        while (places < niveau.getNbElements()) {
            int i = random.nextInt(cases.length);
            if (!allumees[i]) {
                allumees[i] = true;
                places++;
            }
        }
        afficherTout(false);
        ecouteur.onConsigne(ctx.getString(R.string.consigne_grille_regardez, manche + 1, NB_MANCHES));
        handler.postDelayed(() -> afficherTout(true), 600);
        handler.postDelayed(() -> {
            afficherTout(false);
            saisieActive = true;
            ecouteur.onConsigne(ctx.getString(R.string.consigne_grille_a_vous, niveau.getNbElements()));
        }, 600 + niveau.getDureeAffichage());
    }

    private void afficherTout(boolean montrer) {
        for (int i = 0; i < cases.length; i++) {
            View c = cases[i];
            if (trouvees[i]) {
                c.setBackgroundResource(R.drawable.bg_case_trouvee);
                cases[i].setText("✓");
            } else if (ratees[i]) {
                c.setBackgroundResource(R.drawable.bg_case_ratee);
                cases[i].setText("✗");
            } else if (montrer && allumees[i]) {
                c.setBackgroundResource(R.drawable.bg_case_allumee);
                cases[i].setText("");
            } else {
                c.setBackgroundResource(R.drawable.bg_case_eteinte);
                cases[i].setText("");
            }
        }
    }

    private void clic(int i) {
        if (!saisieActive || trouvees[i] || ratees[i]) return;
        if (allumees[i]) {
            trouvees[i] = true;
            nbTrouvees++;
            afficherTout(false);
            ecouteur.onReussite();
            if (nbTrouvees == niveau.getNbElements()) {
                saisieActive = false;
                manche++;
                if (manche >= NB_MANCHES) {
                    ecouteur.onGagne();
                } else {
                    handler.postDelayed(this::nouvelleManche, 900);
                }
            }
        } else {
            ratees[i] = true;
            afficherTout(false);
            if (!ecouteur.onErreur()) saisieActive = false;
        }
    }

    @Override
    public void pause() {
        super.pause();
        if (cases != null) {
            Arrays.fill(trouvees, false);
            Arrays.fill(ratees, false);
            afficherTout(false);
        }
    }

    @Override
    public void reprendre() {
        // Une nouvelle disposition est tirée pour empêcher de mémoriser pendant la pause
        nouvelleManche();
    }

    @Override
    public void sauvegarder(Bundle out) {
        out.putInt("grille_manche", manche);
    }
}
