/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MoteurPaires.java
 * Description : Moteur du mini-jeu Paires (mémoire visuelle)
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
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.model.Niveau;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MoteurPaires extends MoteurJeu {

    private static final String[] SYMBOLES = {
            "🍎", "🍌", "🍇", "🍓", "🍒", "🍍", "🥝", "🍑", "🍉",
            "🐶", "🐱", "🦊", "🐼", "🐸", "🐵", "🦁", "🐯", "🐰"};

    private String[] cartes;
    private boolean[] trouvees;
    private boolean[] visibles;
    private TextView[] vues;
    private int premiere = -1;
    private boolean bloque;
    private boolean memorisationFaite;

    MoteurPaires(Context ctx, FrameLayout plateau, Niveau niveau, Ecouteur ecouteur) {
        super(ctx, plateau, niveau, ecouteur);
    }

    @Override
    public void demarrer(@Nullable Bundle etat) {
        int n = niveau.getLignes() * niveau.getColonnes();
        if (etat != null && etat.getStringArray("paires_cartes") != null) {
            cartes = etat.getStringArray("paires_cartes");
            trouvees = etat.getBooleanArray("paires_trouvees");
            memorisationFaite = true;
        } else {
            List<String> symboles = new ArrayList<>(Arrays.asList(SYMBOLES));
            Collections.shuffle(symboles);
            List<String> paquet = new ArrayList<>();
            for (int i = 0; i < n / 2; i++) {
                paquet.add(symboles.get(i));
                paquet.add(symboles.get(i));
            }
            Collections.shuffle(paquet);
            cartes = paquet.toArray(new String[0]);
            trouvees = new boolean[n];
        }
        visibles = new boolean[n];
        vues = new TextView[n];

        int lignes = estPaysage() ? niveau.getColonnes() : niveau.getLignes();
        int colonnes = estPaysage() ? niveau.getLignes() : niveau.getColonnes();
        final float taille = n > 20 ? 20 : 30;
        creerGrille(lignes, colonnes, index -> {
            TextView carte = new TextView(ctx);
            carte.setGravity(Gravity.CENTER);
            carte.setTextSize(taille);
            carte.setTextColor(ctx.getColor(R.color.texte_inverse));
            carte.setOnClickListener(v -> clic(index));
            vues[index] = carte;
            return carte;
        });

        if (memorisationFaite) {
            saisieActive = true;
            ecouteur.onConsigne(ctx.getString(R.string.consigne_paires));
            afficherTout();
        } else {
            lancerMemorisation();
        }
    }

    private void lancerMemorisation() {
        saisieActive = false;
        Arrays.fill(visibles, true);
        afficherTout();
        ecouteur.onConsigne(ctx.getString(R.string.consigne_memorisez));
        handler.postDelayed(() -> {
            Arrays.fill(visibles, false);
            memorisationFaite = true;
            saisieActive = true;
            afficherTout();
            ecouteur.onConsigne(ctx.getString(R.string.consigne_paires));
        }, niveau.getDureeAffichage());
    }

    private void afficher(int i) {
        TextView v = vues[i];
        if (trouvees[i]) {
            v.setBackgroundResource(R.drawable.bg_carte_trouvee);
            v.setText(cartes[i]);
        } else if (visibles[i]) {
            v.setBackgroundResource(R.drawable.bg_carte_recto);
            v.setText(cartes[i]);
        } else {
            v.setBackgroundResource(R.drawable.bg_carte_verso);
            v.setText("?");
        }
    }

    private void afficherTout() {
        for (int i = 0; i < vues.length; i++) afficher(i);
    }

    private void clic(int i) {
        if (!saisieActive || bloque || trouvees[i] || visibles[i]) return;
        visibles[i] = true;
        afficher(i);
        if (premiere < 0) {
            premiere = i;
            return;
        }
        final int a = premiere;
        premiere = -1;
        if (cartes[a].equals(cartes[i])) {
            trouvees[a] = true;
            trouvees[i] = true;
            afficher(a);
            afficher(i);
            ecouteur.onReussite();
            if (toutesTrouvees()) {
                saisieActive = false;
                ecouteur.onGagne();
            }
        } else {
            bloque = true;
            if (!ecouteur.onErreur()) return;
            handler.postDelayed(() -> {
                visibles[a] = false;
                visibles[i] = false;
                afficher(a);
                afficher(i);
                bloque = false;
            }, 700);
        }
    }

    private boolean toutesTrouvees() {
        for (boolean t : trouvees) if (!t) return false;
        return true;
    }

    @Override
    public void pause() {
        super.pause();
        Arrays.fill(visibles, false);
        premiere = -1;
        bloque = false;
        if (vues != null) afficherTout();
    }

    @Override
    public void reprendre() {
        if (!memorisationFaite) {
            lancerMemorisation();
        } else {
            saisieActive = true;
            ecouteur.onConsigne(ctx.getString(R.string.consigne_paires));
        }
    }

    @Override
    public void sauvegarder(Bundle out) {
        if (memorisationFaite) {
            out.putStringArray("paires_cartes", cartes);
            out.putBooleanArray("paires_trouvees", trouvees);
        }
    }
}
