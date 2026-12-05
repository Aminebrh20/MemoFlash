/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : NiveauAdapter.java
 * Description : Adaptateur (ArrayAdapter) de la grille des 10 niveaux d'un mini-jeu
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
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.utils.UiUtils;

import java.util.List;

public class NiveauAdapter extends ArrayAdapter<Integer> {

    private final int miniJeuId;
    private final int couleur;

    public NiveauAdapter(@NonNull Context context, @NonNull List<Integer> niveaux, int miniJeuId, int couleur) {
        super(context, R.layout.item_niveau, niveaux);
        this.miniJeuId = miniJeuId;
        this.couleur = couleur;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View vue = convertView != null ? convertView
                : LayoutInflater.from(getContext()).inflate(R.layout.item_niveau, parent, false);
        Integer numero = getItem(position);
        if (numero == null) return vue;
        TextView tvNumero = vue.findViewById(R.id.tvNumeroNiveau);
        TextView tvEtoiles = vue.findViewById(R.id.tvEtoilesNiveau);
        boolean debloque = DataRepository.estDebloque(miniJeuId, numero);
        if (debloque) {
            tvNumero.setText(String.valueOf(numero));
            tvEtoiles.setText(UiUtils.etoiles(DataRepository.getEtoiles(miniJeuId, numero)));
            vue.setBackgroundResource(R.drawable.bg_niveau);
            vue.setBackgroundTintList(ColorStateList.valueOf(couleur));
            vue.setAlpha(1f);
        } else {
            tvNumero.setText("🔒");
            tvEtoiles.setText(getContext().getString(R.string.niveau_numero, numero));
            vue.setBackgroundResource(R.drawable.bg_niveau);
            vue.setBackgroundTintList(ColorStateList.valueOf(getContext().getColor(R.color.gris_verrou)));
            vue.setAlpha(0.7f);
        }
        return vue;
    }
}
