/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : LevelsActivity.java
 * Description : Grille des 10 niveaux d'un mini-jeu (verrouillés, débloqués, étoiles)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.GridView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.adapter.NiveauAdapter;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Niveau;
import com.emsi.memoflash.utils.Constants;
import com.emsi.memoflash.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class LevelsActivity extends BaseActivity {

    private MiniJeu jeu;
    private NiveauAdapter adapter;
    private TextView tvResume;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_levels);

        // Donnée reçue depuis l'accueil (getIntExtra)
        int jeuId = getIntent().getIntExtra(Constants.EXTRA_MINI_JEU, MiniJeu.PAIRES);
        jeu = DataRepository.getMiniJeu(jeuId);
        initToolbar(jeu.getNom(), true);

        int couleur = getColor(jeu.getCouleurRes());
        TextView icone = findViewById(R.id.tvIconeNiveaux);
        icone.setText(jeu.getIcone());
        icone.setBackgroundTintList(ColorStateList.valueOf(couleur));
        ((TextView) findViewById(R.id.tvCapaciteNiveaux)).setText(jeu.getCapacite());
        ((TextView) findViewById(R.id.tvDescriptionNiveaux)).setText(jeu.getDescription());
        tvResume = findViewById(R.id.tvResumeNiveaux);
        findViewById(R.id.btnRegles).setOnClickListener(v -> afficherRegles());

        List<Integer> niveaux = new ArrayList<>();
        for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) niveaux.add(n);
        adapter = new NiveauAdapter(this, niveaux, jeuId, couleur);
        GridView grille = findViewById(R.id.gvNiveaux);
        grille.setAdapter(adapter);
        grille.setOnItemClickListener((parent, vue, position, id) -> choisirNiveau(position + 1));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Actualisation après une partie (étoiles, niveaux débloqués)
        adapter.notifyDataSetChanged();
        tvResume.setText(getString(R.string.resume_niveaux,
                DataRepository.getNiveauxReussis(jeu.getId()), MiniJeu.NB_NIVEAUX,
                DataRepository.getTotalEtoiles(jeu.getId()), MiniJeu.NB_NIVEAUX * 3));
    }

    private void choisirNiveau(int numero) {
        if (!DataRepository.estDebloque(jeu.getId(), numero)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.niveau_verrouille)
                    .setMessage(R.string.niveau_verrouille_message)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }
        Niveau niveau = Niveau.pour(jeu.getId(), numero);
        String message = getString(R.string.info_niveau,
                UiUtils.etoiles(DataRepository.getEtoiles(jeu.getId(), numero)),
                DataRepository.getMeilleurScore(jeu.getId(), numero),
                UiUtils.duree(niveau.getTempsLimite()));
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.niveau_numero, numero))
                .setMessage(message)
                .setPositiveButton(R.string.jouer, (d, w) -> lancerPartie(numero))
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    private void lancerPartie(int numero) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(Constants.EXTRA_MINI_JEU, jeu.getId());
        intent.putExtra(Constants.EXTRA_NIVEAU, numero);
        startActivity(intent);
    }

    private void afficherRegles() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.regles_du_jeu)
                .setMessage(jeu.getRegles())
                .setPositiveButton(R.string.compris, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_niveaux, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_regles) {
            afficherRegles();
            return true;
        } else if (item.getItemId() == R.id.action_stats_jeu) {
            Intent intent = new Intent(this, StatsActivity.class);
            intent.putExtra(Constants.EXTRA_FILTRE_JEU, jeu.getId());
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
