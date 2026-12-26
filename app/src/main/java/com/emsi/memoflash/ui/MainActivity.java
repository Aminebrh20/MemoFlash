/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MainActivity.java
 * Description : Écran d'accueil : mini-jeux, défi du jour, série de jours, accès aux autres écrans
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
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.adapter.MiniJeuAdapter;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.utils.Constants;

public class MainActivity extends BaseActivity {

    private TextView tvAvatar, tvBonjour, tvSerie, tvBadges, tvDefi;
    private MiniJeuAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (DataRepository.getJoueur() == null) {
            // Cas où le processus a été recréé : retour à la création du profil
            startActivity(new Intent(this, ProfileActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        initToolbar(getString(R.string.app_name), false);

        tvAvatar = findViewById(R.id.tvAvatarAccueil);
        tvBonjour = findViewById(R.id.tvBonjour);
        tvSerie = findViewById(R.id.tvSerie);
        tvBadges = findViewById(R.id.tvBadgesAccueil);
        tvDefi = findViewById(R.id.tvDefi);

        // Donnée reçue depuis l'écran de création du profil (getStringExtra)
        String pseudo = getIntent().getStringExtra(Constants.EXTRA_PSEUDO);
        if (pseudo != null && savedInstanceState == null) {
            Toast.makeText(this, getString(R.string.bienvenue, pseudo), Toast.LENGTH_LONG).show();
        }

        // Liste des mini-jeux : ListView + ArrayAdapter personnalisé
        ListView lvMiniJeux = findViewById(R.id.lvMiniJeux);
        adapter = new MiniJeuAdapter(this, DataRepository.getMiniJeux());
        lvMiniJeux.setAdapter(adapter);
        lvMiniJeux.setOnItemClickListener((parent, vue, position, id) -> ouvrirNiveaux(position));
        lvMiniJeux.setOnItemLongClickListener((parent, vue, position, id) -> {
            afficherPopupMiniJeu(vue, adapter.getItem(position));
            return true;
        });

        findViewById(R.id.btnDefi).setOnClickListener(v -> lancerDefi());
        findViewById(R.id.btnAccueilStats).setOnClickListener(v -> ouvrir(StatsActivity.class));
        findViewById(R.id.btnAccueilBadges).setOnClickListener(v -> ouvrir(BadgesActivity.class));
        findViewById(R.id.btnAccueilParametres).setOnClickListener(v -> ouvrir(SettingsActivity.class));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmerQuitter();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) rafraichir();
    }

    /** Actualise l'en-tête et la liste après une partie ou une modification des paramètres. */
    private void rafraichir() {
        Joueur joueur = DataRepository.getJoueur();
        tvAvatar.setText(joueur.getAvatar());
        tvBonjour.setText(getString(R.string.bonjour, joueur.getPseudo()));
        tvSerie.setText(getString(R.string.serie_jours, joueur.getSerieJours()));
        tvBadges.setText(getString(R.string.badges_resume, DataRepository.getNbBadgesObtenus(),
                DataRepository.getBadges().size()));
        int[] defi = DataRepository.getDefiDuJour();
        tvDefi.setText(getString(R.string.defi_description,
                DataRepository.getMiniJeu(defi[0]).getNom(), defi[1]));
        adapter.notifyDataSetChanged();
    }

    private void ouvrirNiveaux(int miniJeuId) {
        Intent intent = new Intent(this, LevelsActivity.class);
        intent.putExtra(Constants.EXTRA_MINI_JEU, miniJeuId);
        startActivity(intent);
    }

    private void lancerDefi() {
        int[] defi = DataRepository.getDefiDuJour();
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(Constants.EXTRA_MINI_JEU, defi[0]);
        intent.putExtra(Constants.EXTRA_NIVEAU, defi[1]);
        intent.putExtra(Constants.EXTRA_DEFI, true);
        startActivity(intent);
    }

    private void ouvrir(Class<?> ecran) {
        startActivity(new Intent(this, ecran));
    }

    /** PopupMenu associé à une carte de mini-jeu (appui long). */
    private void afficherPopupMiniJeu(View ancre, MiniJeu jeu) {
        if (jeu == null) return;
        PopupMenu popup = new PopupMenu(this, ancre);
        popup.getMenuInflater().inflate(R.menu.menu_popup_mini_jeu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.popup_continuer) {
                Intent intent = new Intent(this, GameActivity.class);
                intent.putExtra(Constants.EXTRA_MINI_JEU, jeu.getId());
                intent.putExtra(Constants.EXTRA_NIVEAU, DataRepository.getNiveauCourant(jeu.getId()));
                startActivity(intent);
                return true;
            } else if (id == R.id.popup_regles) {
                new AlertDialog.Builder(this)
                        .setTitle(jeu.getIcone() + "  " + jeu.getNom())
                        .setMessage(jeu.getRegles())
                        .setPositiveButton(R.string.compris, null)
                        .show();
                return true;
            } else if (id == R.id.popup_stats) {
                Intent intent = new Intent(this, StatsActivity.class);
                intent.putExtra(Constants.EXTRA_FILTRE_JEU, jeu.getId());
                startActivity(intent);
                return true;
            }
            return false;
        });
        popup.show();
    }

    // ---------------------------------------------------------------- Menu d'options

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_statistiques) {
            ouvrir(StatsActivity.class);
        } else if (id == R.id.action_badges) {
            ouvrir(BadgesActivity.class);
        } else if (id == R.id.action_classement) {
            ouvrir(LeaderboardActivity.class);
        } else if (id == R.id.action_parametres) {
            ouvrir(SettingsActivity.class);
        } else if (id == R.id.action_a_propos) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.a_propos)
                    .setIcon(R.drawable.ic_logo)
                    .setMessage(R.string.a_propos_message)
                    .setPositiveButton(R.string.ok, null)
                    .show();
        } else if (id == R.id.action_quitter) {
            confirmerQuitter();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void confirmerQuitter() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.quitter)
                .setMessage(R.string.quitter_message)
                .setPositiveButton(R.string.quitter, (d, w) -> finishAffinity())
                .setNegativeButton(R.string.annuler, null)
                .show();
    }
}
