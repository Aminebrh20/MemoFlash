/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : PartieAdapter.java
 * Description : Adaptateur (ArrayAdapter) de l'historique des parties
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Partie;
import com.emsi.memoflash.utils.UiUtils;

import java.util.List;

public class PartieAdapter extends ArrayAdapter<Partie> {

    public PartieAdapter(@NonNull Context context, @NonNull List<Partie> parties) {
        super(context, R.layout.item_partie, parties);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View vue = convertView != null ? convertView
                : LayoutInflater.from(getContext()).inflate(R.layout.item_partie, parent, false);
        Partie p = getItem(position);
        if (p == null) return vue;
        MiniJeu jeu = DataRepository.getMiniJeu(p.getMiniJeuId());
        ((TextView) vue.findViewById(R.id.tvIconePartie)).setText(jeu.getIcone());
        ((TextView) vue.findViewById(R.id.tvTitrePartie)).setText(
                getContext().getString(R.string.titre_partie, jeu.getNom(), p.getNiveau()));
        ((TextView) vue.findViewById(R.id.tvDetailPartie)).setText(
                getContext().getString(R.string.detail_partie, p.getDateFormatee(), p.getPrecision()));
        ((TextView) vue.findViewById(R.id.tvScorePartie)).setText(
                getContext().getString(R.string.score_points, p.getScore()));
        TextView etoiles = vue.findViewById(R.id.tvEtoilesPartie);
        etoiles.setText(p.isTerminee() ? UiUtils.etoiles(p.getEtoiles())
                : getContext().getString(R.string.partie_non_terminee));
        return vue;
    }
}
