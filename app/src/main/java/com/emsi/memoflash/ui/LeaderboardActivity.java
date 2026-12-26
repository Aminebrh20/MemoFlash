/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : LeaderboardActivity.java
 * Description : Écran du classement en ligne chargé en HTTP JSON avec Volley
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import com.emsi.memoflash.R;
import com.emsi.memoflash.adapter.LeaderboardAdapter;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.LeaderboardEntry;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.network.ApiCallback;
import com.emsi.memoflash.network.ApiClient;
import com.emsi.memoflash.network.MemoFlashApiService;

import java.util.ArrayList;
import java.util.List;

public class LeaderboardActivity extends BaseActivity {

    private static final String REQUEST_TAG = "leaderboard_request";

    private Spinner spFiltre;
    private ProgressBar pbChargement;
    private View layoutEtat;
    private TextView tvEtat;
    private LeaderboardAdapter adapter;
    private final List<LeaderboardEntry> entries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);
        initToolbar(getString(R.string.titre_classement), true);

        spFiltre = findViewById(R.id.spFiltreClassement);
        pbChargement = findViewById(R.id.pbClassement);
        layoutEtat = findViewById(R.id.layoutEtatClassement);
        tvEtat = findViewById(R.id.tvEtatClassement);

        Joueur joueur = DataRepository.getJoueur();
        String currentId = joueur != null ? joueur.getRemoteId() : null;
        adapter = new LeaderboardAdapter(this, entries, currentId);
        ListView lvClassement = findViewById(R.id.lvClassement);
        lvClassement.setAdapter(adapter);

        List<String> filtres = new ArrayList<>();
        filtres.add(getString(R.string.tous_les_jeux));
        for (MiniJeu jeu : DataRepository.getMiniJeux()) {
            filtres.add(jeu.getIcone() + "  " + jeu.getNom());
        }
        ArrayAdapter<String> adapterFiltre = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filtres);
        adapterFiltre.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiltre.setAdapter(adapterFiltre);

        spFiltre.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                chargerClassement();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        findViewById(R.id.btnActualiserClassement).setOnClickListener(v -> chargerClassement());
        findViewById(R.id.btnReessayerClassement).setOnClickListener(v -> chargerClassement());
    }

    private void chargerClassement() {
        int miniJeuId = spFiltre.getSelectedItemPosition() - 1;
        ApiClient.cancelAll(REQUEST_TAG);
        pbChargement.setVisibility(View.VISIBLE);
        layoutEtat.setVisibility(View.GONE);
        entries.clear();
        adapter.notifyDataSetChanged();

        MemoFlashApiService.fetchLeaderboard(this, miniJeuId, 20, REQUEST_TAG,
                new ApiCallback<List<LeaderboardEntry>>() {
                    @Override
                    public void onSuccess(List<LeaderboardEntry> result) {
                        if (isFinishing() || isDestroyed()) return;
                        pbChargement.setVisibility(View.GONE);
                        entries.clear();
                        entries.addAll(result);
                        adapter.notifyDataSetChanged();
                        if (entries.isEmpty()) {
                            tvEtat.setText(R.string.classement_vide);
                            layoutEtat.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing() || isDestroyed()) return;
                        pbChargement.setVisibility(View.GONE);
                        tvEtat.setText(getString(R.string.serveur_erreur, message));
                        layoutEtat.setVisibility(View.VISIBLE);
                    }
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        ApiClient.cancelAll(REQUEST_TAG);
    }
}
