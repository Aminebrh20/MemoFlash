/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : StatsActivity.java
 * Description : Statistiques de progression sur 7 et 30 jours et historique des parties
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.adapter.PartieAdapter;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Partie;
import com.emsi.memoflash.model.Statistique;
import com.emsi.memoflash.network.MemoFlashApiService;
import com.emsi.memoflash.utils.Constants;
import com.emsi.memoflash.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StatsActivity extends BaseActivity {

    private static final int[] IDS_BARRES = {R.id.pbPrecision0, R.id.pbPrecision1, R.id.pbPrecision2, R.id.pbPrecision3};
    private static final int[] IDS_POURCENTAGES = {R.id.tvPrecision0, R.id.tvPrecision1, R.id.tvPrecision2, R.id.tvPrecision3};
    private static final int[] IDS_NOMS = {R.id.tvNomPrecision0, R.id.tvNomPrecision1, R.id.tvNomPrecision2, R.id.tvNomPrecision3};

    private View entete;
    private Spinner spFiltreJeu;
    private RadioGroup rgPeriode;
    private ListView lvHistorique;
    private PartieAdapter adapter;
    private final List<Partie> parties = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        initToolbar(getString(R.string.titre_statistiques), true);

        lvHistorique = findViewById(R.id.lvHistorique);
        entete = LayoutInflater.from(this).inflate(R.layout.header_statistiques, lvHistorique, false);
        lvHistorique.addHeaderView(entete, null, false);
        adapter = new PartieAdapter(this, parties);
        lvHistorique.setAdapter(adapter);

        spFiltreJeu = entete.findViewById(R.id.spFiltreJeu);
        rgPeriode = entete.findViewById(R.id.rgPeriode);

        // Spinner alimenté par un ArrayAdapter à partir d'une collection Java
        List<String> filtres = new ArrayList<>();
        filtres.add(getString(R.string.tous_les_jeux));
        for (MiniJeu jeu : DataRepository.getMiniJeux()) filtres.add(jeu.getIcone() + "  " + jeu.getNom());
        ArrayAdapter<String> adapterFiltre = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filtres);
        adapterFiltre.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiltreJeu.setAdapter(adapterFiltre);

        int filtreInitial = getIntent().getIntExtra(Constants.EXTRA_FILTRE_JEU, -1);
        if (savedInstanceState == null) spFiltreJeu.setSelection(filtreInitial + 1);

        for (int i = 0; i < 4; i++) {
            ((TextView) entete.findViewById(IDS_NOMS[i])).setText(DataRepository.getMiniJeu(i).getNom());
        }

        spFiltreJeu.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                rafraichir();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        rgPeriode.setOnCheckedChangeListener((groupe, idCoche) -> rafraichir());

        lvHistorique.setOnItemClickListener((parent, vue, position, id) -> {
            Partie p = (Partie) parent.getItemAtPosition(position);
            if (p != null) afficherDetails(p);
        });
        lvHistorique.setOnItemLongClickListener((parent, vue, position, id) -> {
            Partie p = (Partie) parent.getItemAtPosition(position);
            if (p != null) afficherPopupPartie(vue, p);
            return true;
        });
        rafraichir();
    }

    @Override
    protected void onResume() {
        super.onResume();
        rafraichir();
    }

    private int getJours() {
        return rgPeriode.getCheckedRadioButtonId() == R.id.rb7Jours ? 7 : 30;
    }

    /** Recharge les données filtrées et actualise l'affichage. */
    private void rafraichir() {
        int jeu = spFiltreJeu.getSelectedItemPosition() - 1;
        int jours = getJours();
        parties.clear();
        parties.addAll(DataRepository.getParties(jeu, jours));
        adapter.notifyDataSetChanged();

        Statistique s = Statistique.calculer(parties);
        ((TextView) entete.findViewById(R.id.tvStatParties)).setText(String.valueOf(s.nbParties));
        ((TextView) entete.findViewById(R.id.tvStatMeilleur)).setText(String.valueOf(s.meilleurScore));
        ((TextView) entete.findViewById(R.id.tvStatPrecision)).setText(
                String.format(Locale.FRANCE, "%.0f %%", s.precisionMoy));
        ((TextView) entete.findViewById(R.id.tvStatTemps)).setText(UiUtils.duree(s.tempsTotal));
        entete.findViewById(R.id.tvAucunePartie).setVisibility(parties.isEmpty() ? View.VISIBLE : View.GONE);

        for (int i = 0; i < 4; i++) {
            Statistique sj = DataRepository.getStatistique(i, jours);
            ((ProgressBar) entete.findViewById(IDS_BARRES[i])).setProgress(Math.round(sj.precisionMoy));
            ((TextView) entete.findViewById(IDS_POURCENTAGES[i])).setText(sj.nbParties == 0 ? "–"
                    : String.format(Locale.FRANCE, "%.0f %%", sj.precisionMoy));
        }
    }

    private void afficherDetails(Partie p) {
        MiniJeu jeu = DataRepository.getMiniJeu(p.getMiniJeuId());
        new AlertDialog.Builder(this)
                .setTitle(jeu.getIcone() + "  " + getString(R.string.titre_partie, jeu.getNom(), p.getNiveau()))
                .setMessage(getString(R.string.details_partie, p.getDateFormatee(), p.getScore(),
                        p.getReussites(), p.getErreurs(), p.getPrecision(), p.getDureeFormatee(),
                        p.isTerminee() ? UiUtils.etoiles(p.getEtoiles()) : getString(R.string.partie_non_terminee)))
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    /** PopupMenu associé à un élément de l'historique (appui long). */
    private void afficherPopupPartie(View ancre, Partie p) {
        PopupMenu popup = new PopupMenu(this, ancre);
        popup.getMenuInflater().inflate(R.menu.menu_popup_partie, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.popup_details) {
                afficherDetails(p);
            } else if (id == R.id.popup_rejouer) {
                Intent intent = new Intent(this, GameActivity.class);
                intent.putExtra(Constants.EXTRA_MINI_JEU, p.getMiniJeuId());
                intent.putExtra(Constants.EXTRA_NIVEAU, p.getNiveau());
                startActivity(intent);
            } else if (id == R.id.popup_supprimer) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.supprimer_partie)
                        .setMessage(R.string.supprimer_partie_message)
                        .setPositiveButton(R.string.supprimer, (d, w) -> {
                            DataRepository.supprimerPartie(p.getId());
                            MemoFlashApiService.syncInBackground(this);
                            rafraichir();
                            Toast.makeText(this, R.string.partie_supprimee, Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton(R.string.annuler, null)
                        .show();
            }
            return true;
        });
        popup.show();
    }
}
