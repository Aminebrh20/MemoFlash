/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : BadgeAdapter.java
 * Description : Adaptateur (ArrayAdapter) de la grille des badges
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
import com.emsi.memoflash.model.Badge;

import java.util.List;

public class BadgeAdapter extends ArrayAdapter<Badge> {

    public BadgeAdapter(@NonNull Context context, @NonNull List<Badge> badges) {
        super(context, R.layout.item_badge, badges);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View vue = convertView != null ? convertView
                : LayoutInflater.from(getContext()).inflate(R.layout.item_badge, parent, false);
        Badge b = getItem(position);
        if (b == null) return vue;
        TextView icone = vue.findViewById(R.id.tvIconeBadge);
        icone.setText(b.isObtenu() ? b.getIcone() : "🔒");
        ((TextView) vue.findViewById(R.id.tvNomBadge)).setText(b.getNom());
        ((TextView) vue.findViewById(R.id.tvEtatBadge)).setText(b.isObtenu()
                ? getContext().getString(R.string.badge_obtenu_le, b.getDateFormatee())
                : getContext().getString(R.string.badge_verrouille));
        vue.setAlpha(b.isObtenu() ? 1f : 0.55f);
        return vue;
    }
}
