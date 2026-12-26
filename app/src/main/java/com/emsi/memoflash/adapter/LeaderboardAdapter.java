/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : LeaderboardAdapter.java
 * Description : Adaptateur (ArrayAdapter) du classement distant récupéré via Volley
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
import com.emsi.memoflash.model.LeaderboardEntry;

import java.util.List;

public class LeaderboardAdapter extends ArrayAdapter<LeaderboardEntry> {

    private final String currentClientId;

    public LeaderboardAdapter(@NonNull Context context, @NonNull List<LeaderboardEntry> entries,
                              @Nullable String currentClientId) {
        super(context, R.layout.item_leaderboard, entries);
        this.currentClientId = currentClientId;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View vue = convertView != null ? convertView
                : LayoutInflater.from(getContext()).inflate(R.layout.item_leaderboard, parent, false);
        LeaderboardEntry entry = getItem(position);
        if (entry == null) return vue;

        boolean estMoi = currentClientId != null && currentClientId.equals(entry.getClientId());
        vue.setBackgroundResource(estMoi ? R.drawable.bg_carte_courante : R.drawable.bg_carte_surface);

        String rangTexte;
        if (entry.getRang() == 1) rangTexte = "🥇";
        else if (entry.getRang() == 2) rangTexte = "🥈";
        else if (entry.getRang() == 3) rangTexte = "🥉";
        else rangTexte = "#" + entry.getRang();

        ((TextView) vue.findViewById(R.id.tvRangClassement)).setText(rangTexte);
        ((TextView) vue.findViewById(R.id.tvAvatarClassement)).setText(entry.getAvatar());
        ((TextView) vue.findViewById(R.id.tvPseudoClassement)).setText(
                estMoi ? getContext().getString(R.string.classement_vous, entry.getPseudo())
                        : entry.getPseudo());
        ((TextView) vue.findViewById(R.id.tvDetailClassement)).setText(
                getContext().getString(R.string.classement_detail,
                        entry.getNbParties(), entry.getMeilleurScore(), entry.getSerieJours()));
        ((TextView) vue.findViewById(R.id.tvScoreClassement)).setText(
                getContext().getString(R.string.score_points, entry.getScoreTotal()));
        ((TextView) vue.findViewById(R.id.tvEtoilesClassement)).setText(
                getContext().getString(R.string.classement_etoiles, entry.getTotalEtoiles()));
        return vue;
    }
}
