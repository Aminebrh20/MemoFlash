/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : ResultActivity.java
 * Description : Écran de résultat : score, étoiles, meilleur score, badge débloqué
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Badge;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Partie;
import com.emsi.memoflash.network.MemoFlashApiService;
import com.emsi.memoflash.utils.Constants;
import com.emsi.memoflash.utils.UiUtils;

public class ResultActivity extends BaseActivity {

    private MiniJeu jeu;
    private int numeroNiveau;
    private boolean defi;
    private int score;
    private int etoiles;
    private int precision;
    private boolean record;
    private String badges = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        Intent intent = getIntent();
        jeu = DataRepository.getMiniJeu(intent.getIntExtra(Constants.EXTRA_MINI_JEU, 0));
        numeroNiveau = intent.getIntExtra(Constants.EXTRA_NIVEAU, 1);
        int reussites = intent.getIntExtra(Constants.EXTRA_REUSSITES, 0);
        int erreurs = intent.getIntExtra(Constants.EXTRA_ERREURS, 0);
        int duree = intent.getIntExtra(Constants.EXTRA_DUREE, 0);
        int restant = intent.getIntExtra(Constants.EXTRA_RESTANT, 0);
        boolean terminee = intent.getBooleanExtra(Constants.EXTRA_TERMINEE, false);
        defi = intent.getBooleanExtra(Constants.EXTRA_DEFI, false);
        initToolbar(getString(R.string.titre_resultat), false);

        if (savedInstanceState == null) {
            // Enregistrement de la partie (une seule fois, pas à chaque rotation)
            int ancienRecord = DataRepository.getMeilleurScore(jeu.getId(), numeroNiveau);
            Partie p = DataRepository.enregistrerPartie(jeu.getId(), numeroNiveau, reussites,
                    erreurs, duree, restant, terminee, defi);
            MemoFlashApiService.syncInBackground(this);
            score = p.getScore();
            etoiles = p.getEtoiles();
            precision = p.getPrecision();
            record = score > ancienRecord && score > 0;
            StringBuilder sb = new StringBuilder();
            for (Badge b : DataRepository.getDerniersBadges()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(b.getIcone()).append("  ").append(b.getNom());
            }
            badges = sb.toString();
        } else {
            score = savedInstanceState.getInt("score");
            etoiles = savedInstanceState.getInt("etoiles");
            precision = savedInstanceState.getInt("precision");
            record = savedInstanceState.getBoolean("record");
            badges = savedInstanceState.getString("badges", "");
        }

        boolean reussi = etoiles >= 1;
        ((TextView) findViewById(R.id.tvEmojiResultat)).setText(reussi ? "🏆" : (terminee ? "🙂" : "💥"));
        ((TextView) findViewById(R.id.tvTitreResultat)).setText(
                reussi ? R.string.resultat_bravo : (terminee ? R.string.resultat_presque : R.string.resultat_echec));
        ((TextView) findViewById(R.id.tvJeuResultat)).setText(
                getString(R.string.titre_partie, jeu.getNom(), numeroNiveau));
        RatingBar rbEtoiles = findViewById(R.id.rbEtoiles);
        rbEtoiles.setRating(etoiles);
        ((TextView) findViewById(R.id.tvScoreResultat)).setText(getString(R.string.score_points, score));
        ((TextView) findViewById(R.id.tvReussitesResultat)).setText(String.valueOf(reussites));
        ((TextView) findViewById(R.id.tvErreursResultat)).setText(String.valueOf(erreurs));
        ((TextView) findViewById(R.id.tvPrecisionResultat)).setText(getString(R.string.pourcentage, precision));
        ((TextView) findViewById(R.id.tvDureeResultat)).setText(UiUtils.duree(duree));

        TextView tvMeilleur = findViewById(R.id.tvMeilleurScore);
        tvMeilleur.setText(record ? getString(R.string.nouveau_record)
                : getString(R.string.meilleur_score, DataRepository.getMeilleurScore(jeu.getId(), numeroNiveau)));

        TextView tvBadge = findViewById(R.id.tvBadgeDebloque);
        if (badges.isEmpty()) {
            tvBadge.setVisibility(View.GONE);
        } else {
            tvBadge.setVisibility(View.VISIBLE);
            tvBadge.setText(getString(R.string.badge_debloque, badges));
        }
        findViewById(R.id.tvDefiReussi).setVisibility(defi && reussi ? View.VISIBLE : View.GONE);

        Button btnSuivant = findViewById(R.id.btnSuivant);
        btnSuivant.setEnabled(reussi && numeroNiveau < MiniJeu.NB_NIVEAUX);
        btnSuivant.setOnClickListener(v -> lancer(numeroNiveau + 1));
        findViewById(R.id.btnRejouer).setOnClickListener(v -> lancer(numeroNiveau));
        findViewById(R.id.btnRetourNiveaux).setOnClickListener(v -> retourNiveaux());
    }

    private void lancer(int niveau) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(Constants.EXTRA_MINI_JEU, jeu.getId());
        intent.putExtra(Constants.EXTRA_NIVEAU, niveau);
        startActivity(intent);
        finish();
    }

    private void retourNiveaux() {
        if (defi) {
            // Le défi a été lancé depuis l'accueil : on ouvre la grille des niveaux du mini-jeu
            Intent intent = new Intent(this, LevelsActivity.class);
            intent.putExtra(Constants.EXTRA_MINI_JEU, jeu.getId());
            startActivity(intent);
        }
        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("score", score);
        outState.putInt("etoiles", etoiles);
        outState.putInt("precision", precision);
        outState.putBoolean("record", record);
        outState.putString("badges", badges);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_resultat, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_partager) {
            Intent partage = new Intent(Intent.ACTION_SEND);
            partage.setType("text/plain");
            partage.putExtra(Intent.EXTRA_TEXT, getString(R.string.texte_partage,
                    score, jeu.getNom(), numeroNiveau, UiUtils.etoiles(etoiles)));
            startActivity(Intent.createChooser(partage, getString(R.string.partager)));
            return true;
        } else if (id == R.id.action_accueil) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
