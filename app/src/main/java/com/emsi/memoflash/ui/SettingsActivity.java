/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : SettingsActivity.java
 * Description : Paramètres : profil, son, vibration, langue, thème, rappel quotidien, réinitialisation
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.Parametres;
import com.emsi.memoflash.utils.Constants;
import com.emsi.memoflash.utils.UiUtils;

import java.util.Locale;

public class SettingsActivity extends BaseActivity {

    private static final String[] LANGUES = {"Français", "English", "العربية"};

    private TextView tvAvatar, tvHeureRappel;
    private EditText etPseudo;
    private SwitchCompat swSon, swVibration, swRappel;
    private CheckBox cbDaltonien;
    private Spinner spLangue;
    private RadioGroup rgTheme;
    private Button btnHeureRappel;
    private String avatar;
    private int heure, minute;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        initToolbar(getString(R.string.titre_parametres), true);

        tvAvatar = findViewById(R.id.tvAvatarParametres);
        etPseudo = findViewById(R.id.etPseudoParametres);
        swSon = findViewById(R.id.swSon);
        swVibration = findViewById(R.id.swVibration);
        cbDaltonien = findViewById(R.id.cbDaltonien);
        spLangue = findViewById(R.id.spLangue);
        rgTheme = findViewById(R.id.rgTheme);
        swRappel = findViewById(R.id.swRappel);
        btnHeureRappel = findViewById(R.id.btnHeureRappel);
        tvHeureRappel = findViewById(R.id.tvHeureRappel);

        ArrayAdapter<String> adapterLangues = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, LANGUES);
        adapterLangues.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLangue.setAdapter(adapterLangues);

        Parametres p = DataRepository.getParametres();
        Joueur joueur = DataRepository.getJoueur();
        if (savedInstanceState == null) {
            avatar = joueur != null ? joueur.getAvatar() : Constants.AVATARS[0];
            heure = p.rappelHeure;
            minute = p.rappelMinute;
            etPseudo.setText(joueur != null ? joueur.getPseudo() : "");
            swSon.setChecked(p.son);
            swVibration.setChecked(p.vibration);
            cbDaltonien.setChecked(p.modeDaltonien);
            spLangue.setSelection(p.langue);
            rgTheme.check(p.theme == Parametres.THEME_SOMBRE ? R.id.rbSombre
                    : p.theme == Parametres.THEME_SYSTEME ? R.id.rbSysteme : R.id.rbClair);
            swRappel.setChecked(p.rappelActif);
        } else {
            avatar = savedInstanceState.getString("avatar");
            heure = savedInstanceState.getInt("heure");
            minute = savedInstanceState.getInt("minute");
        }
        tvAvatar.setText(avatar);
        afficherHeure();
        btnHeureRappel.setEnabled(swRappel.isChecked());

        tvAvatar.setOnClickListener(v -> choisirAvatar());
        findViewById(R.id.btnChangerAvatar).setOnClickListener(v -> choisirAvatar());
        swRappel.setOnCheckedChangeListener((b, coche) -> btnHeureRappel.setEnabled(coche));
        btnHeureRappel.setOnClickListener(v -> choisirHeure());
        findViewById(R.id.btnEnregistrer).setOnClickListener(v -> enregistrer());
        findViewById(R.id.btnReinitialiser).setOnClickListener(v -> confirmerReinitialisation());
    }

    /** PopupMenu listant les avatars disponibles. */
    private void choisirAvatar() {
        PopupMenu popup = new PopupMenu(this, tvAvatar);
        for (int i = 0; i < Constants.AVATARS.length; i++) {
            popup.getMenu().add(0, i, i, Constants.AVATARS[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            avatar = Constants.AVATARS[item.getItemId()];
            tvAvatar.setText(avatar);
            return true;
        });
        popup.show();
    }

    private void choisirHeure() {
        new TimePickerDialog(this, (picker, h, m) -> {
            heure = h;
            minute = m;
            afficherHeure();
        }, heure, minute, true).show();
    }

    private void afficherHeure() {
        tvHeureRappel.setText(String.format(Locale.FRANCE, "%02d:%02d", heure, minute));
    }

    private void enregistrer() {
        String pseudo = etPseudo.getText().toString().trim();
        if (TextUtils.isEmpty(pseudo) || pseudo.length() < 2) {
            etPseudo.setError(getString(R.string.erreur_pseudo));
            return;
        }
        Joueur joueur = DataRepository.getJoueur();
        if (joueur != null) {
            joueur.setPseudo(pseudo);
            joueur.setAvatar(avatar);
        }
        Parametres p = DataRepository.getParametres();
        p.son = swSon.isChecked();
        p.vibration = swVibration.isChecked();
        p.modeDaltonien = cbDaltonien.isChecked();
        p.langue = spLangue.getSelectedItemPosition();
        p.rappelActif = swRappel.isChecked();
        p.rappelHeure = heure;
        p.rappelMinute = minute;
        int idTheme = rgTheme.getCheckedRadioButtonId();
        int nouveauTheme = idTheme == R.id.rbSombre ? Parametres.THEME_SOMBRE
                : idTheme == R.id.rbSysteme ? Parametres.THEME_SYSTEME : Parametres.THEME_CLAIR;
        boolean themeChange = nouveauTheme != p.theme;
        p.theme = nouveauTheme;

        String message = getString(R.string.parametres_enregistres);
        if (p.rappelActif) {
            message += "\n" + getString(R.string.rappel_programme, String.format(Locale.FRANCE, "%02d:%02d", heure, minute));
        }
        if (p.langue != 0) message += "\n" + getString(R.string.langue_bientot);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        if (themeChange) UiUtils.appliquerTheme(p.theme);
        finish();
    }

    private void confirmerReinitialisation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reinitialiser)
                .setMessage(R.string.reinitialiser_message)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton(R.string.reinitialiser, (d, w) -> {
                    DataRepository.reinitialiserProgression();
                    Toast.makeText(this, R.string.progression_reinitialisee, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("avatar", avatar);
        outState.putInt("heure", heure);
        outState.putInt("minute", minute);
    }
}
