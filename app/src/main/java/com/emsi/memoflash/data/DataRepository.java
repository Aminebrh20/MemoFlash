/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : DataRepository.java
 * Description : Source de données unique adossée à SQLite (MemoFlashDbHelper) et SharedPreferences (PreferencesManager)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.emsi.memoflash.R;
import com.emsi.memoflash.model.Badge;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Parametres;
import com.emsi.memoflash.model.Partie;
import com.emsi.memoflash.model.Statistique;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Dépôt central de l'application (architecture offline-first).
 * Toutes les données sont persistées immédiatement dans SQLite et SharedPreferences ;
 * la couche réseau Volley synchronise ensuite ces données avec le serveur distant.
 */
public final class DataRepository {

    public static final int VERROUILLE = -1;
    private static final long JOUR = 24L * 60 * 60 * 1000;

    private static MemoFlashDbHelper dbHelper;
    private static PreferencesManager preferences;
    private static boolean initialized = false;

    private static Joueur joueur;
    private static Parametres parametres = new Parametres();
    private static final List<MiniJeu> miniJeux = new ArrayList<>();
    private static final List<Badge> badges = new ArrayList<>();
    /** Cache en mémoire reflétant la table progression (-1 = niveau verrouillé). */
    private static final int[][] etoiles = new int[4][MiniJeu.NB_NIVEAUX];
    private static final int[][] meilleursScores = new int[4][MiniJeu.NB_NIVEAUX];
    private static final List<Badge> derniersBadges = new ArrayList<>();

    static {
        initialiserMiniJeux();
        initialiserProgressionCache();
    }

    private DataRepository() { }

    // ------------------------------------------------------------------ Initialisation

    public static synchronized void init(Context context) {
        if (initialized) return;
        Context appContext = context.getApplicationContext();
        dbHelper = new MemoFlashDbHelper(appContext);
        preferences = new PreferencesManager(appContext);
        parametres = preferences.chargerParametres();
        joueur = dbHelper.getJoueur();
        badges.clear();
        badges.addAll(dbHelper.getBadges());
        dbHelper.chargerProgression(etoiles, meilleursScores);
        initialized = true;
    }

    public static synchronized boolean isInitialized() {
        return initialized;
    }

    private static void verifierInit() {
        if (!initialized || dbHelper == null || preferences == null) {
            throw new IllegalStateException("DataRepository.init(context) doit être appelé avant utilisation.");
        }
    }

    private static void initialiserMiniJeux() {
        miniJeux.clear();
        miniJeux.add(new MiniJeu(MiniJeu.PAIRES, "Paires", "Mémoire visuelle",
                "Retrouvez les paires de cartes identiques.",
                "Les cartes sont montrées quelques secondes puis retournées face cachée. "
                        + "Touchez deux cartes à la fois pour retrouver les paires identiques. "
                        + "Chaque paire trouvée est une réussite, chaque paire ratée une erreur.",
                "🃏", R.color.jeu_paires));
        miniJeux.add(new MiniJeu(MiniJeu.SEQUENCE, "Séquence lumineuse", "Mémoire de travail",
                "Reproduisez la séquence de pastilles colorées.",
                "Des pastilles colorées s'allument dans un certain ordre. Reproduisez la séquence "
                        + "en touchant les pastilles dans le même ordre. Trois manches par niveau ; "
                        + "la partie s'arrête à la troisième erreur.",
                "💡", R.color.jeu_sequence));
        miniJeux.add(new MiniJeu(MiniJeu.GRILLE_FLASH, "Grille flash", "Mémoire spatiale",
                "Retrouvez les cases qui se sont allumées.",
                "Des cases s'allument pendant un court instant puis s'éteignent. Touchez toutes les "
                        + "cases dont vous vous souvenez. Trois manches par niveau ; la partie "
                        + "s'arrête à la troisième erreur.",
                "🔲", R.color.jeu_grille));
        miniJeux.add(new MiniJeu(MiniJeu.COULEUR_PIEGE, "Couleur piège", "Attention sélective",
                "Touchez la couleur de l'encre, pas le mot !",
                "Un nom de couleur s'affiche dans une autre couleur d'encre. Touchez le bouton "
                        + "correspondant à la couleur de l'ENCRE. À partir du niveau 5, la consigne "
                        + "est parfois inversée : lisez-la bien !",
                "🎨", R.color.jeu_couleur));
    }

    private static void initialiserProgressionCache() {
        for (int j = 0; j < 4; j++) {
            for (int n = 0; n < MiniJeu.NB_NIVEAUX; n++) {
                etoiles[j][n] = (n == 0) ? 0 : VERROUILLE;
                meilleursScores[j][n] = 0;
            }
        }
    }

    // ------------------------------------------------------------------ Joueur et paramètres

    public static synchronized Joueur getJoueur() { return joueur; }

    public static synchronized void creerJoueur(String pseudo, String avatar, long dateNaissance) {
        verifierInit();
        joueur = new Joueur(pseudo, avatar, dateNaissance);
        dbHelper.saveJoueur(joueur);
        preferences.setAuthToken(null);
        preferences.setLastSyncAt(0L);
        preferences.setResetPending(false);
    }

    public static synchronized void mettreAJourJoueur(String pseudo, String avatar) {
        verifierInit();
        if (joueur == null) return;
        joueur.setPseudo(pseudo);
        joueur.setAvatar(avatar);
        dbHelper.saveJoueur(joueur);
    }

    public static synchronized Parametres getParametres() { return parametres; }

    public static synchronized void sauvegarderParametres() {
        verifierInit();
        preferences.sauvegarderParametres(parametres);
    }

    public static synchronized PreferencesManager getPreferences() {
        verifierInit();
        return preferences;
    }

    // ------------------------------------------------------------------ Mini-jeux et niveaux

    public static List<MiniJeu> getMiniJeux() { return Collections.unmodifiableList(miniJeux); }

    public static MiniJeu getMiniJeu(int id) { return miniJeux.get(id); }

    public static synchronized int getEtoiles(int jeu, int niveau) { return etoiles[jeu][niveau - 1]; }

    public static synchronized boolean estDebloque(int jeu, int niveau) {
        return etoiles[jeu][niveau - 1] != VERROUILLE;
    }

    public static synchronized int getMeilleurScore(int jeu, int niveau) {
        return meilleursScores[jeu][niveau - 1];
    }

    /** Nombre de niveaux réussis (au moins une étoile) pour un mini-jeu. */
    public static synchronized int getNiveauxReussis(int jeu) {
        int total = 0;
        for (int e : etoiles[jeu]) if (e >= 1) total++;
        return total;
    }

    public static synchronized int getTotalEtoiles(int jeu) {
        int total = 0;
        for (int e : etoiles[jeu]) if (e > 0) total += e;
        return total;
    }

    /** Premier niveau débloqué non encore réussi (ou le dernier niveau). */
    public static synchronized int getNiveauCourant(int jeu) {
        for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) {
            if (etoiles[jeu][n - 1] == 0) return n;
        }
        int dernier = 1;
        for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) if (estDebloque(jeu, n)) dernier = n;
        return dernier;
    }

    /** Défi du jour : un mini-jeu et un niveau tirés au hasard (graine = jour courant UTC). */
    public static int[] getDefiDuJour() {
        long jour = System.currentTimeMillis() / JOUR;
        Random r = new Random(jour);
        return new int[]{r.nextInt(4), 1 + r.nextInt(5)};
    }

    // ------------------------------------------------------------------ Parties

    public static synchronized Partie enregistrerPartie(int jeu, int niveau, int reussites, int erreurs,
                                                        int duree, int secondesRestantes, boolean terminee,
                                                        boolean defi) {
        verifierInit();
        long maintenant = System.currentTimeMillis();
        int restantValide = Math.max(0, secondesRestantes);
        int score = Partie.calculerScore(reussites, erreurs, terminee ? restantValide : 0, niveau);
        int nbEtoiles = terminee ? Partie.calculerEtoiles(reussites, erreurs) : 0;
        String uuid = UUID.randomUUID().toString();

        Partie brouillon = new Partie(0, uuid, jeu, niveau, maintenant, score, reussites,
                erreurs, Math.max(0, duree), restantValide, nbEtoiles, terminee, defi, false);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long insertedId;
        derniersBadges.clear();
        db.beginTransaction();
        try {
            insertedId = dbHelper.insertPartie(db, brouillon);
            mettreAJourProgressionDb(db, brouillon);
            if (defi && nbEtoiles >= 1 && joueur != null) {
                long aujourdHui = maintenant / JOUR;
                long dernier = joueur.getDernierDefiJour();
                if (dernier != aujourdHui) {
                    int nouvelleSerie = (dernier == aujourdHui - 1) ? joueur.getSerieJours() + 1 : 1;
                    joueur.setSerieJours(nouvelleSerie);
                    joueur.setDernierDefiJour(aujourdHui);
                    dbHelper.saveJoueur(joueur);
                }
            }
            verifierBadges(db, derniersBadges);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        return new Partie((int) insertedId, uuid, jeu, niveau, maintenant, score, reussites,
                erreurs, Math.max(0, duree), restantValide, nbEtoiles, terminee, defi, false);
    }

    private static void mettreAJourProgressionDb(SQLiteDatabase db, Partie p) {
        int j = p.getMiniJeuId();
        int i = p.getNiveau() - 1;
        if (etoiles[j][i] == VERROUILLE) etoiles[j][i] = 0;
        etoiles[j][i] = Math.max(etoiles[j][i], p.getEtoiles());
        meilleursScores[j][i] = Math.max(meilleursScores[j][i], p.getScore());
        dbHelper.upsertProgression(db, j, p.getNiveau(), etoiles[j][i], meilleursScores[j][i]);

        if (p.getEtoiles() >= 1 && i + 1 < MiniJeu.NB_NIVEAUX && etoiles[j][i + 1] == VERROUILLE) {
            etoiles[j][i + 1] = 0;
            dbHelper.upsertProgression(db, j, p.getNiveau() + 1, 0, meilleursScores[j][i + 1]);
        }
    }

    /** Vérifie et persiste les badges débloqués ; les nouveaux sont ajoutés à la liste fournie. */
    private static void verifierBadges(SQLiteDatabase db, List<Badge> nouveaux) {
        List<Partie> toutes = dbHelper.getAllParties();
        boolean[] joues = new boolean[4];
        boolean premiere = false, troisEtoiles = false, lynx = false;
        for (Partie p : toutes) {
            joues[p.getMiniJeuId()] = true;
            if (p.isTerminee()) premiere = true;
            if (p.getEtoiles() == 3) troisEtoiles = true;
            if (p.getMiniJeuId() == MiniJeu.COULEUR_PIEGE && p.isTerminee() && p.getPrecision() >= 90) {
                lynx = true;
            }
        }
        boolean tous = joues[0] && joues[1] && joues[2] && joues[3];
        boolean collection = true;
        for (int[] jeu : etoiles) {
            for (int e : jeu) {
                if (e < 3) collection = false;
            }
        }
        boolean[] conditions = {
                premiere,
                troisEtoiles,
                tous,
                lynx,
                joueur != null && joueur.getSerieJours() >= 7,
                etoiles[MiniJeu.PAIRES][9] >= 1,
                toutes.size() >= 50,
                collection
        };
        for (int i = 0; i < badges.size() && i < conditions.length; i++) {
            Badge b = badges.get(i);
            if (conditions[i] && !b.isObtenu()) {
                b.obtenir();
                dbHelper.updateBadgeDate(db, b.getId(), b.getDateObtention());
                if (nouveaux != null) nouveaux.add(b);
            }
        }
    }

    /** Badges débloqués lors de la dernière partie enregistrée. */
    public static synchronized List<Badge> getDerniersBadges() {
        return new ArrayList<>(derniersBadges);
    }

    /** Parties filtrées par mini-jeu (-1 = tous) sur les N derniers jours, via SQLite. */
    public static synchronized List<Partie> getParties(int jeu, int jours) {
        verifierInit();
        long limite = System.currentTimeMillis() - jours * JOUR;
        return dbHelper.getParties(jeu, limite);
    }

    public static synchronized Statistique getStatistique(int jeu, int jours) {
        return Statistique.calculer(getParties(jeu, jours));
    }

    public static synchronized boolean supprimerPartie(int id) {
        verifierInit();
        String deletedUuid = dbHelper.deletePartieAndRecalculate(id, etoiles, meilleursScores);
        return deletedUuid != null;
    }

    // ------------------------------------------------------------------ Badges

    public static synchronized List<Badge> getBadges() { return Collections.unmodifiableList(badges); }

    public static synchronized int getNbBadgesObtenus() {
        int n = 0;
        for (Badge b : badges) if (b.isObtenu()) n++;
        return n;
    }

    // ------------------------------------------------------------------ Synchronisation Volley

    public static synchronized List<Partie> getPartiesNonSynchronisees() {
        verifierInit();
        return dbHelper.getUnsyncedParties();
    }

    public static synchronized void marquerPartiesSynchronisees(List<String> clientUuids) {
        verifierInit();
        dbHelper.markPartiesSynced(clientUuids);
    }

    public static synchronized List<String> getSuppressionsEnAttente() {
        verifierInit();
        return dbHelper.getPendingDeletes();
    }

    public static synchronized void retirerSuppressionsEnAttente(List<String> uuids) {
        verifierInit();
        dbHelper.removePendingDeletes(uuids);
    }

    public static synchronized int getPendingSyncCount() {
        verifierInit();
        return dbHelper.countUnsyncedParties()
                + dbHelper.countPendingDeletes()
                + (preferences.isResetPending() ? 1 : 0);
    }

    // ------------------------------------------------------------------ Réinitialisation

    public static synchronized void reinitialiserProgression() {
        verifierInit();
        if (joueur != null) {
            joueur.setSerieJours(0);
            joueur.setDernierDefiJour(-1L);
        }
        dbHelper.resetProgression(joueur);
        for (Badge b : badges) b.retirer();
        derniersBadges.clear();
        initialiserProgressionCache();
        if (preferences.getAuthToken() != null) {
            preferences.setResetPending(true);
        }
    }
}
