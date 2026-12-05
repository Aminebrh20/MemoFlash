/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MiniJeuAdapter.java
 * Description : Adaptateur (ArrayAdapter) affichant les 4 mini-jeux sur l'écran d'accueil
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.MiniJeu;

import java.util.List;

public class MiniJeuAdapter extends ArrayAdapter<MiniJeu> {

    public MiniJeuAdapter(@NonNull Context context, @NonNull List<MiniJeu> jeux) {
        super(context, R.layout.item_mini_jeu, jeux);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View vue = convertView != null ? convertView
                : LayoutInflater.from(getContext()).inflate(R.layout.item_mini_jeu, parent, false);
        MiniJeu jeu = getItem(position);
        if (jeu == null) return vue;
        int couleur = getContext().getColor(jeu.getCouleurRes());

        TextView icone = vue.findViewById(R.id.tvIconeJeu);
        icone.setText(jeu.getIcone());
        icone.setBackgroundTintList(ColorStateList.valueOf(couleur));
        ((TextView) vue.findViewById(R.id.tvNomJeu)).setText(jeu.getNom());
        TextView capacite = vue.findViewById(R.id.tvCapaciteJeu);
        capacite.setText(jeu.getCapacite());
        capacite.setTextColor(couleur);
        ((TextView) vue.findViewById(R.id.tvDescriptionJeu)).setText(jeu.getDescription());

        int reussis = DataRepository.getNiveauxReussis(jeu.getId());
        ProgressBar progression = vue.findViewById(R.id.pbProgressionJeu);
        progression.setMax(MiniJeu.NB_NIVEAUX);
        progression.setProgress(reussis);
        progression.setProgressTintList(ColorStateList.valueOf(couleur));
        ((TextView) vue.findViewById(R.id.tvProgressionJeu)).setText(getContext().getString(
                R.string.progression_jeu, reussis, MiniJeu.NB_NIVEAUX,
                DataRepository.getTotalEtoiles(jeu.getId())));
        return vue;
    }
}
