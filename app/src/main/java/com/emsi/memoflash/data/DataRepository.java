/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : DataRepository.java
 * Description : Données de l'application en mémoire, initialisées avec des données fictives (collections Java)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.data;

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

/**
 * Source de données unique de l'application pour le TP1.
 * Les données sont fictives et stockées dans des collections Java ;
 * elles seront remplacées par une base SQLite dans les prochains TP.
 */
public final class DataRepository {

    public static final int VERROUILLE = -1;
    private static final long JOUR = 24L * 60 * 60 * 1000;

    private static Joueur joueur;
    private static final Parametres parametres = new Parametres();
    private static final List<MiniJeu> miniJeux = new ArrayList<>();
    private static final List<Partie> parties = new ArrayList<>();
    private static final List<Badge> badges = new ArrayList<>();
    /** Étoiles obtenues par mini-jeu et par niveau (-1 = niveau verrouillé). */
    private static final int[][] etoiles = new int[4][MiniJeu.NB_NIVEAUX];
    private static final int[][] meilleursScores = new int[4][MiniJeu.NB_NIVEAUX];
    private static final List<Badge> derniersBadges = new ArrayList<>();
    private static int prochainIdPartie = 1;

    static {
        initialiserMiniJeux();
        initialiserBadges();
        initialiserProgression();
        initialiserHistoriqueFictif();
    }

    private DataRepository() { }

    // ------------------------------------------------------------------ Initialisation

    private static void initialiserMiniJeux() {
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

    private static void initialiserBadges() {
        badges.add(new Badge(1, "Premier pas", "Terminer une première partie", "🎯", 0));
        badges.add(new Badge(2, "Perfectionniste", "Obtenir 3 étoiles sur un niveau", "⭐", 0));
        badges.add(new Badge(3, "Explorateur", "Jouer aux 4 mini-jeux", "🧭", 0));
        badges.add(new Badge(4, "Œil de lynx", "Atteindre 90 % de précision à Couleur piège", "👁", 0));
        badges.add(new Badge(5, "Série de 7", "Réussir le défi du jour 7 jours de suite", "🔥", 0));
        badges.add(new Badge(6, "Mémoire d'éléphant", "Réussir le niveau 10 de Paires", "🐘", 0));
        badges.add(new Badge(7, "Marathonien", "Jouer 50 parties", "🏃", 0));
        badges.add(new Badge(8, "Collectionneur", "Obtenir 3 étoiles sur tous les niveaux", "👑", 0));
    }

    private static void initialiserProgression() {
        for (int j = 0; j < 4; j++) {
            for (int n = 0; n < MiniJeu.NB_NIVEAUX; n++) {
                etoiles[j][n] = (n == 0) ? 0 : VERROUILLE;
                meilleursScores[j][n] = 0;
            }
        }
    }

    private static void initialiserHistoriqueFictif() {
        long maintenant = System.currentTimeMillis();
        ajouterFictive(MiniJeu.PAIRES, 1, 3, 0, 20, maintenant - 25 * JOUR);
        ajouterFictive(MiniJeu.COULEUR_PIEGE, 1, 22, 3, 30, maintenant - 20 * JOUR);
        ajouterFictive(MiniJeu.COULEUR_PIEGE, 2, 25, 1, 33, maintenant - 15 * JOUR);
        ajouterFictive(MiniJeu.SEQUENCE, 1, 3, 0, 35, maintenant - 12 * JOUR);
        ajouterFictive(MiniJeu.PAIRES, 2, 6, 2, 48, maintenant - 9 * JOUR);
        ajouterFictive(MiniJeu.GRILLE_FLASH, 1, 9, 1, 40, maintenant - 6 * JOUR);
        ajouterFictive(MiniJeu.SEQUENCE, 2, 3, 1, 50, maintenant - 5 * JOUR);
        ajouterFictive(MiniJeu.PAIRES, 3, 6, 1, 40, maintenant - 3 * JOUR);
        ajouterFictive(MiniJeu.SEQUENCE, 3, 2, 3, 61, maintenant - 2 * JOUR);
        ajouterFictive(MiniJeu.PAIRES, 4, 8, 4, 70, maintenant - JOUR);
        verifierBadges(null);
        derniersBadges.clear();
    }

    private static void ajouterFictive(int jeu, int niveau, int reussites, int erreurs,
                                       int duree, long date) {
        boolean terminee = !(MiniJeu.SEQUENCE == jeu && erreurs >= 3);
        int restant = Math.max(0, com.emsi.memoflash.model.Niveau.pour(jeu, niveau).getTempsLimite() - duree);
        int score = Partie.calculerScore(reussites, erreurs, terminee ? restant : 0, niveau);
        int nbEtoiles = terminee ? Partie.calculerEtoiles(reussites, erreurs) : 0;
        Partie p = new Partie(prochainIdPartie++, jeu, niveau, date, score, reussites,
                erreurs, duree, nbEtoiles, terminee);
        parties.add(p);
        mettreAJourProgression(p);
    }

    // ------------------------------------------------------------------ Joueur et paramètres

    public static Joueur getJoueur() { return joueur; }

    public static void creerJoueur(String pseudo, String avatar, long dateNaissance) {
        joueur = new Joueur(pseudo, avatar, dateNaissance);
        joueur.setSerieJours(3); // donnée fictive
    }

    public static Parametres getParametres() { return parametres; }

    // ------------------------------------------------------------------ Mini-jeux et niveaux

    public static List<MiniJeu> getMiniJeux() { return miniJeux; }

    public static MiniJeu getMiniJeu(int id) { return miniJeux.get(id); }

    public static int getEtoiles(int jeu, int niveau) { return etoiles[jeu][niveau - 1]; }

    public static boolean estDebloque(int jeu, int niveau) {
        return etoiles[jeu][niveau - 1] != VERROUILLE;
    }

    public static int getMeilleurScore(int jeu, int niveau) { return meilleursScores[jeu][niveau - 1]; }

    /** Nombre de niveaux réussis (au moins une étoile) pour un mini-jeu. */
    public static int getNiveauxReussis(int jeu) {
        int total = 0;
        for (int e : etoiles[jeu]) if (e >= 1) total++;
        return total;
    }

    public static int getTotalEtoiles(int jeu) {
        int total = 0;
        for (int e : etoiles[jeu]) if (e > 0) total += e;
        return total;
    }

    /** Premier niveau débloqué non encore réussi (ou le dernier niveau). */
    public static int getNiveauCourant(int jeu) {
        for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) {
            if (etoiles[jeu][n - 1] == 0) return n;
        }
        int dernier = 1;
        for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) if (estDebloque(jeu, n)) dernier = n;
        return dernier;
    }

    /** Défi du jour : un mini-jeu et un niveau tirés au hasard (graine = jour courant). */
    public static int[] getDefiDuJour() {
        long jour = System.currentTimeMillis() / JOUR;
        Random r = new Random(jour);
        return new int[]{r.nextInt(4), 1 + r.nextInt(5)};
    }

    // ------------------------------------------------------------------ Parties

    public static Partie enregistrerPartie(int jeu, int niveau, int reussites, int erreurs,
                                           int duree, int secondesRestantes, boolean terminee,
                                           boolean defi) {
        int score = Partie.calculerScore(reussites, erreurs, terminee ? secondesRestantes : 0, niveau);
        int nbEtoiles = terminee ? Partie.calculerEtoiles(reussites, erreurs) : 0;
        Partie p = new Partie(prochainIdPartie++, jeu, niveau, System.currentTimeMillis(),
                score, reussites, erreurs, duree, nbEtoiles, terminee);
        parties.add(p);
        mettreAJourProgression(p);
        if (defi && nbEtoiles >= 1 && joueur != null) {
            joueur.setSerieJours(joueur.getSerieJours() + 1);
        }
        derniersBadges.clear();
        verifierBadges(derniersBadges);
        return p;
    }

    private static void mettreAJourProgression(Partie p) {
        int j = p.getMiniJeuId();
        int i = p.getNiveau() - 1;
        if (etoiles[j][i] == VERROUILLE) etoiles[j][i] = 0;
        etoiles[j][i] = Math.max(etoiles[j][i], p.getEtoiles());
        meilleursScores[j][i] = Math.max(meilleursScores[j][i], p.getScore());
        if (p.getEtoiles() >= 1 && i + 1 < MiniJeu.NB_NIVEAUX && etoiles[j][i + 1] == VERROUILLE) {
            etoiles[j][i + 1] = 0; // déblocage du niveau suivant
        }
    }

    /** Vérifie les conditions des badges ; les nouveaux badges sont ajoutés à la liste fournie. */
    private static void verifierBadges(List<Badge> nouveaux) {
        boolean[] joues = new boolean[4];
        boolean premiere = false, troisEtoiles = false, lynx = false;
        for (Partie p : parties) {
            joues[p.getMiniJeuId()] = true;
            if (p.isTerminee()) premiere = true;
            if (p.getEtoiles() == 3) troisEtoiles = true;
            if (p.getMiniJeuId() == MiniJeu.COULEUR_PIEGE && p.isTerminee() && p.getPrecision() >= 90) lynx = true;
        }
        boolean tous = joues[0] && joues[1] && joues[2] && joues[3];
        boolean collection = true;
        for (int[] jeu : etoiles) for (int e : jeu) if (e < 3) collection = false;
        boolean[] conditions = {
                premiere, troisEtoiles, tous, lynx,
                joueur != null && joueur.getSerieJours() >= 7,
                etoiles[MiniJeu.PAIRES][9] >= 1,
                parties.size() >= 50, collection
        };
        for (int i = 0; i < badges.size(); i++) {
            Badge b = badges.get(i);
            if (conditions[i] && !b.isObtenu()) {
                b.obtenir();
                if (nouveaux != null) nouveaux.add(b);
            }
        }
    }

    /** Badges débloqués lors de la dernière partie enregistrée. */
    public static List<Badge> getDerniersBadges() { return derniersBadges; }

    /** Parties filtrées par mini-jeu (-1 = tous) sur les N derniers jours, de la plus récente à la plus ancienne. */
    public static List<Partie> getParties(int jeu, int jours) {
        long limite = System.currentTimeMillis() - jours * JOUR;
        List<Partie> resultat = new ArrayList<>();
        for (Partie p : parties) {
            if ((jeu < 0 || p.getMiniJeuId() == jeu) && p.getDate() >= limite) resultat.add(p);
        }
        Collections.sort(resultat, (a, b) -> Long.compare(b.getDate(), a.getDate()));
        return resultat;
    }

    public static Statistique getStatistique(int jeu, int jours) {
        return Statistique.calculer(getParties(jeu, jours));
    }

    public static boolean supprimerPartie(int id) {
        for (int i = 0; i < parties.size(); i++) {
            if (parties.get(i).getId() == id) {
                parties.remove(i);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Badges

    public static List<Badge> getBadges() { return badges; }

    public static int getNbBadgesObtenus() {
        int n = 0;
        for (Badge b : badges) if (b.isObtenu()) n++;
        return n;
    }

    // ------------------------------------------------------------------ Réinitialisation

    public static void reinitialiserProgression() {
        parties.clear();
        for (Badge b : badges) b.retirer();
        initialiserProgression();
        if (joueur != null) joueur.setSerieJours(0);
    }
}
