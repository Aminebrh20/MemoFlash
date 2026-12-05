/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : BadgesActivity.java
 * Description : Badges obtenus et verrouillés, avec leur condition
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.os.Bundle;
import android.widget.GridView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.adapter.BadgeAdapter;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Badge;

public class BadgesActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_badges);
        initToolbar(getString(R.string.titre_badges), true);

        int obtenus = DataRepository.getNbBadgesObtenus();
        int total = DataRepository.getBadges().size();
        ((TextView) findViewById(R.id.tvResumeBadges)).setText(getString(R.string.badges_resume, obtenus, total));
        ProgressBar pb = findViewById(R.id.pbBadges);
        pb.setMax(total);
        pb.setProgress(obtenus);

        GridView grille = findViewById(R.id.gvBadges);
        BadgeAdapter adapter = new BadgeAdapter(this, DataRepository.getBadges());
        grille.setAdapter(adapter);
        grille.setOnItemClickListener((parent, vue, position, id) -> {
            Badge b = adapter.getItem(position);
            if (b == null) return;
            String etat = b.isObtenu() ? getString(R.string.badge_obtenu_le, b.getDateFormatee())
                    : getString(R.string.badge_a_debloquer);
            new AlertDialog.Builder(this)
                    .setTitle(b.getIcone() + "  " + b.getNom())
                    .setMessage(getString(R.string.badge_details, b.getCondition(), etat))
                    .setPositiveButton(R.string.ok, null)
                    .show();
        });
    }
}
