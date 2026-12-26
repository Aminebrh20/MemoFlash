/*
 * Projet : MémoFlash - API REST Backend (Node.js + SQLite intégré)
 * Fichier : backend/server.js
 * Description : Serveur HTTP REST sans dépendance externe pour la synchronisation Volley de l'app Android
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
'use strict';

const http = require('node:http');
const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');
const { URL } = require('node:url');
const { DatabaseSync } = require('node:sqlite');

const API_VERSION = '1.0.0';
const MAX_BODY_BYTES = 1024 * 1024; // 1 Mo
const JOUR_MS = 24 * 60 * 60 * 1000;
const NB_JEUX = 4;
const NB_NIVEAUX = 10;
const VERROUILLE = -1;

const PAIRES_LIGNES = [3, 4, 4, 4, 5, 5, 6, 6, 6, 6];
const PAIRES_COLONNES = [2, 3, 3, 4, 4, 4, 4, 5, 6, 6];

const BADGES_CATALOG = [
  { id: 1, nom: 'Premier pas', condition: 'Terminer une première partie', icone: '🎯' },
  { id: 2, nom: 'Perfectionniste', condition: 'Obtenir 3 étoiles sur un niveau', icone: '⭐' },
  { id: 3, nom: 'Explorateur', condition: 'Jouer aux 4 mini-jeux', icone: '🧭' },
  { id: 4, nom: 'Œil de lynx', condition: 'Atteindre 90 % de précision à Couleur piège', icone: '👁' },
  { id: 5, nom: 'Série de 7', condition: 'Réussir le défi du jour 7 jours de suite', icone: '🔥' },
  { id: 6, nom: "Mémoire d'éléphant", condition: 'Réussir le niveau 10 de Paires', icone: '🐘' },
  { id: 7, nom: 'Marathonien', condition: 'Jouer 50 parties', icone: '🏃' },
  { id: 8, nom: 'Collectionneur', condition: 'Obtenir 3 étoiles sur tous les niveaux', icone: '👑' },
];

const UUID_REGEX = /^[A-Za-z0-9_-]{8,80}$/;

function getTempsLimite(miniJeuId, niveau) {
  const n = Math.max(1, Math.min(NB_NIVEAUX, niveau));
  switch (miniJeuId) {
    case 0: {
      const l = PAIRES_LIGNES[n - 1];
      const c = PAIRES_COLONNES[n - 1];
      return 40 + l * c * 3 - n * 2;
    }
    case 1:
      return 60 + n * 6;
    case 2:
      return 60 + n * 5;
    default:
      return 30 + Math.trunc(((n - 1) * 30) / 9);
  }
}

/** Formule identique à Partie.calculerScore(...) côté Android. */
function calculerScore(reussites, erreurs, secondesRestantes, niveau) {
  const brut = 100.0 * reussites - 25.0 * erreurs + 2.0 * secondesRestantes;
  return Math.max(0, Math.round(brut * (1 + 0.1 * (niveau - 1))));
}

/** Formule identique à Partie.calculerEtoiles(...) côté Android. */
function calculerEtoiles(reussites, erreurs) {
  const total = reussites + erreurs;
  if (total === 0) return 0;
  const precision = (100.0 * reussites) / total;
  if (precision >= 95) return 3;
  if (precision >= 75) return 2;
  if (precision >= 50) return 1;
  return 0;
}

function hashToken(token) {
  return crypto.createHash('sha256').update(token).digest('hex');
}

function safeCompareHex(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
  return crypto.timingSafeEqual(Buffer.from(a, 'hex'), Buffer.from(b, 'hex'));
}

function toInt(value, fallback) {
  if (typeof value === 'number' && Number.isFinite(value)) return Math.trunc(value);
  if (typeof value === 'string' && value.trim() !== '' && /^-?\d+$/.test(value.trim())) {
    return Number.parseInt(value.trim(), 10);
  }
  return fallback;
}

function openDatabase(dbPath) {
  if (dbPath !== ':memory:') {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA foreign_keys = ON;');
  if (dbPath !== ':memory:') {
    db.exec('PRAGMA journal_mode = WAL;');
  }
  db.exec(`
    CREATE TABLE IF NOT EXISTS players (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      client_id TEXT UNIQUE NOT NULL,
      token_hash TEXT NOT NULL,
      pseudo TEXT NOT NULL,
      avatar TEXT NOT NULL,
      date_creation INTEGER NOT NULL,
      date_naissance INTEGER NOT NULL DEFAULT 0,
      serie_jours INTEGER NOT NULL DEFAULT 0,
      dernier_defi_jour INTEGER NOT NULL DEFAULT -1,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS progression (
      player_id INTEGER NOT NULL,
      mini_jeu_id INTEGER NOT NULL,
      niveau INTEGER NOT NULL,
      etoiles INTEGER NOT NULL,
      meilleur_score INTEGER NOT NULL DEFAULT 0,
      PRIMARY KEY (player_id, mini_jeu_id, niveau),
      FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS games (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      player_id INTEGER NOT NULL,
      client_uuid TEXT UNIQUE NOT NULL,
      mini_jeu_id INTEGER NOT NULL,
      niveau INTEGER NOT NULL,
      date INTEGER NOT NULL,
      score INTEGER NOT NULL,
      reussites INTEGER NOT NULL,
      erreurs INTEGER NOT NULL,
      duree INTEGER NOT NULL,
      secondes_restantes INTEGER NOT NULL DEFAULT 0,
      etoiles INTEGER NOT NULL,
      terminee INTEGER NOT NULL,
      defi INTEGER NOT NULL DEFAULT 0,
      FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
    );

    CREATE INDEX IF NOT EXISTS idx_games_player_date ON games (player_id, date DESC);
    CREATE INDEX IF NOT EXISTS idx_games_jeu ON games (mini_jeu_id);

    CREATE TABLE IF NOT EXISTS player_badges (
      player_id INTEGER NOT NULL,
      badge_id INTEGER NOT NULL,
      date_obtention INTEGER NOT NULL DEFAULT 0,
      PRIMARY KEY (player_id, badge_id),
      FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
    );
  `);
  return db;
}

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization, Accept',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
  });
  res.end(body);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_BODY_BYTES) {
        req.destroy();
        const err = new Error('Requête trop volumineuse (max 1 Mo)');
        err.statusCode = 413;
        reject(err);
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) {
        resolve({});
        return;
      }
      try {
        const raw = Buffer.concat(chunks).toString('utf8').trim();
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        const err = new Error('JSON invalide');
        err.statusCode = 400;
        reject(err);
      }
    });
    req.on('error', reject);
  });
}

function extractBearerToken(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  const token = header.slice(7).trim();
  return token.length > 0 ? token : null;
}

function createServer(options = {}) {
  const dbPath = options.dbPath || process.env.DB_PATH || path.join(__dirname, 'data', 'memoflash_server.db');
  const db = openDatabase(dbPath);

  const stmts = {
    getPlayerByClientId: db.prepare('SELECT * FROM players WHERE client_id = ?'),
    getPlayerByTokenHash: db.prepare('SELECT * FROM players WHERE token_hash = ?'),
    getPlayerById: db.prepare('SELECT * FROM players WHERE id = ?'),
    insertPlayer: db.prepare(`
      INSERT INTO players (client_id, token_hash, pseudo, avatar, date_creation, date_naissance, serie_jours, dernier_defi_jour, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `),
    updatePlayer: db.prepare(`
      UPDATE players
      SET pseudo = ?, avatar = ?, date_naissance = ?, serie_jours = ?, dernier_defi_jour = ?, updated_at = ?
      WHERE id = ?
    `),
    updatePlayerStreak: db.prepare('UPDATE players SET serie_jours = ?, dernier_defi_jour = ?, updated_at = ? WHERE id = ?'),
    upsertProgression: db.prepare(`
      INSERT INTO progression (player_id, mini_jeu_id, niveau, etoiles, meilleur_score)
      VALUES (?, ?, ?, ?, ?)
      ON CONFLICT(player_id, mini_jeu_id, niveau) DO UPDATE SET
        etoiles = excluded.etoiles,
        meilleur_score = excluded.meilleur_score
    `),
    getProgression: db.prepare('SELECT mini_jeu_id, niveau, etoiles, meilleur_score FROM progression WHERE player_id = ? ORDER BY mini_jeu_id ASC, niveau ASC'),
    upsertBadge: db.prepare(`
      INSERT INTO player_badges (player_id, badge_id, date_obtention)
      VALUES (?, ?, ?)
      ON CONFLICT(player_id, badge_id) DO UPDATE SET
        date_obtention = excluded.date_obtention
    `),
    getPlayerBadges: db.prepare('SELECT badge_id, date_obtention FROM player_badges WHERE player_id = ? ORDER BY badge_id ASC'),
    resetBadges: db.prepare('UPDATE player_badges SET date_obtention = 0 WHERE player_id = ?'),
    getGameByUuid: db.prepare('SELECT * FROM games WHERE client_uuid = ?'),
    insertGame: db.prepare(`
      INSERT INTO games (player_id, client_uuid, mini_jeu_id, niveau, date, score, reussites, erreurs, duree, secondes_restantes, etoiles, terminee, defi)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      ON CONFLICT(client_uuid) DO NOTHING
    `),
    getGamesAll: db.prepare('SELECT * FROM games WHERE player_id = ? ORDER BY date DESC, id DESC'),
    getGamesByJeuAndDate: db.prepare('SELECT * FROM games WHERE player_id = ? AND mini_jeu_id = ? AND date >= ? ORDER BY date DESC, id DESC'),
    getGamesByDate: db.prepare('SELECT * FROM games WHERE player_id = ? AND date >= ? ORDER BY date DESC, id DESC'),
    deleteGameOwned: db.prepare('DELETE FROM games WHERE player_id = ? AND client_uuid = ?'),
    deleteAllGames: db.prepare('DELETE FROM games WHERE player_id = ?'),
    leaderboardAll: db.prepare(`
      SELECT
        p.client_id AS clientId,
        p.pseudo AS pseudo,
        p.avatar AS avatar,
        p.serie_jours AS serieJours,
        COALESCE(SUM(pr.meilleur_score), 0) AS scoreTotal,
        COALESCE(SUM(CASE WHEN pr.etoiles > 0 THEN pr.etoiles ELSE 0 END), 0) AS totalEtoiles,
        COALESCE(MAX(pr.meilleur_score), 0) AS meilleurScore,
        (SELECT COUNT(*) FROM games g WHERE g.player_id = p.id) AS nbParties
      FROM players p
      LEFT JOIN progression pr ON pr.player_id = p.id
      GROUP BY p.id
      HAVING nbParties > 0
      ORDER BY scoreTotal DESC, totalEtoiles DESC, meilleurScore DESC
      LIMIT ?
    `),
    leaderboardByJeu: db.prepare(`
      SELECT
        p.client_id AS clientId,
        p.pseudo AS pseudo,
        p.avatar AS avatar,
        p.serie_jours AS serieJours,
        COALESCE(SUM(pr.meilleur_score), 0) AS scoreTotal,
        COALESCE(SUM(CASE WHEN pr.etoiles > 0 THEN pr.etoiles ELSE 0 END), 0) AS totalEtoiles,
        COALESCE(MAX(pr.meilleur_score), 0) AS meilleurScore,
        (SELECT COUNT(*) FROM games g WHERE g.player_id = p.id AND g.mini_jeu_id = ?) AS nbParties
      FROM players p
      LEFT JOIN progression pr ON pr.player_id = p.id AND pr.mini_jeu_id = ?
      GROUP BY p.id
      HAVING nbParties > 0
      ORDER BY scoreTotal DESC, totalEtoiles DESC, meilleurScore DESC
      LIMIT ?
    `),
  };

  function seedPlayerDefaults(playerId) {
    for (let j = 0; j < NB_JEUX; j += 1) {
      for (let n = 1; n <= NB_NIVEAUX; n += 1) {
        stmts.upsertProgression.run(playerId, j, n, n === 1 ? 0 : VERROUILLE, 0);
      }
    }
    for (const badge of BADGES_CATALOG) {
      stmts.upsertBadge.run(playerId, badge.id, 0);
    }
  }

  function recalculateProgressionAndBadges(playerId) {
    const etoiles = Array.from({ length: NB_JEUX }, () =>
      Array.from({ length: NB_NIVEAUX }, (_, i) => (i === 0 ? 0 : VERROUILLE))
    );
    const scores = Array.from({ length: NB_JEUX }, () => Array(NB_NIVEAUX).fill(0));
    const games = stmts.getGamesAll.all(playerId);

    // Déverrouillage / meilleurs scores depuis les parties restantes
    const ordered = [...games].sort((a, b) => a.niveau - b.niveau || a.id - b.id);
    for (const g of ordered) {
      const j = g.mini_jeu_id;
      const i = g.niveau - 1;
      if (j < 0 || j >= NB_JEUX || i < 0 || i >= NB_NIVEAUX) continue;
      if (etoiles[j][i] === VERROUILLE) etoiles[j][i] = 0;
      etoiles[j][i] = Math.max(etoiles[j][i], g.etoiles);
      scores[j][i] = Math.max(scores[j][i], g.score);
      if (g.etoiles >= 1 && i + 1 < NB_NIVEAUX && etoiles[j][i + 1] === VERROUILLE) {
        etoiles[j][i + 1] = 0;
      }
    }

    for (let j = 0; j < NB_JEUX; j += 1) {
      for (let n = 0; n < NB_NIVEAUX; n += 1) {
        stmts.upsertProgression.run(playerId, j, n + 1, etoiles[j][n], scores[j][n]);
      }
    }

    const player = stmts.getPlayerById.get(playerId);
    const joues = [false, false, false, false];
    let premiere = false;
    let troisEtoiles = false;
    let lynx = false;

    for (const g of games) {
      joues[g.mini_jeu_id] = true;
      if (g.terminee === 1) premiere = true;
      if (g.etoiles === 3) troisEtoiles = true;
      const total = g.reussites + g.erreurs;
      const precision = total === 0 ? 0 : Math.round((100 * g.reussites) / total);
      if (g.mini_jeu_id === 3 && g.terminee === 1 && precision >= 90) lynx = true;
    }

    const tous = joues.every(Boolean);
    const collection = etoiles.every((row) => row.every((e) => e >= 3));
    const conditions = [
      premiere,
      troisEtoiles,
      tous,
      lynx,
      Boolean(player && player.serie_jours >= 7),
      etoiles[0][9] >= 1,
      games.length >= 50,
      collection,
    ];

    const existingRows = stmts.getPlayerBadges.all(playerId);
    const existingDates = new Map(existingRows.map((r) => [r.badge_id, r.date_obtention]));
    const now = Date.now();
    for (let i = 0; i < BADGES_CATALOG.length; i += 1) {
      const id = BADGES_CATALOG[i].id;
      const current = existingDates.get(id) || 0;
      if (conditions[i] && current === 0) {
        stmts.upsertBadge.run(playerId, id, now);
      }
    }
  }

  function runInTransaction(fn) {
    db.exec('BEGIN IMMEDIATE');
    try {
      const result = fn();
      db.exec('COMMIT');
      return result;
    } catch (err) {
      db.exec('ROLLBACK');
      throw err;
    }
  }

  function formatPlayer(row) {
    return {
      clientId: row.client_id,
      pseudo: row.pseudo,
      avatar: row.avatar,
      dateCreation: row.date_creation,
      dateNaissance: row.date_naissance,
      serieJours: row.serie_jours,
      dernierDefiJour: row.dernier_defi_jour,
    };
  }

  function formatGame(row) {
    return {
      clientUuid: row.client_uuid,
      miniJeuId: row.mini_jeu_id,
      niveau: row.niveau,
      date: row.date,
      score: row.score,
      reussites: row.reussites,
      erreurs: row.erreurs,
      duree: row.duree,
      secondesRestantes: row.secondes_restantes,
      etoiles: row.etoiles,
      terminee: row.terminee === 1,
      defi: row.defi === 1,
    };
  }

  function formatProgression(playerId) {
    return stmts.getProgression.all(playerId).map((r) => ({
      miniJeuId: r.mini_jeu_id,
      niveau: r.niveau,
      etoiles: r.etoiles,
      meilleurScore: r.meilleur_score,
    }));
  }

  function formatBadges(playerId) {
    const rows = stmts.getPlayerBadges.all(playerId);
    const dates = new Map(rows.map((r) => [r.badge_id, r.date_obtention]));
    return BADGES_CATALOG.map((b) => ({
      id: b.id,
      nom: b.nom,
      condition: b.condition,
      icone: b.icone,
      dateObtention: dates.get(b.id) || 0,
    }));
  }

  function validateGamePayload(raw) {
    if (!raw || typeof raw !== 'object') return { error: 'Partie invalide' };
    const clientUuid = typeof raw.clientUuid === 'string' ? raw.clientUuid.trim() : '';
    if (!UUID_REGEX.test(clientUuid)) return { error: 'clientUuid invalide' };

    const miniJeuId = toInt(raw.miniJeuId, -1);
    const niveau = toInt(raw.niveau, 0);
    if (miniJeuId < 0 || miniJeuId >= NB_JEUX) return { error: 'miniJeuId invalide (0..3)' };
    if (niveau < 1 || niveau > NB_NIVEAUX) return { error: 'niveau invalide (1..10)' };

    const reussites = toInt(raw.reussites, -1);
    const erreurs = toInt(raw.erreurs, -1);
    const duree = toInt(raw.duree, -1);
    if (reussites < 0 || reussites > 5000) return { error: 'reussites invalide' };
    if (erreurs < 0 || erreurs > 5000) return { error: 'erreurs invalide' };
    if (duree < 0 || duree > 86400) return { error: 'duree invalide' };

    const maxTemps = getTempsLimite(miniJeuId, niveau);
    const rawRestant = toInt(raw.secondesRestantes, 0);
    const secondesRestantes = Math.max(0, Math.min(maxTemps, rawRestant));
    const terminee = Boolean(raw.terminee);
    const defi = Boolean(raw.defi);
    const date = toInt(raw.date, Date.now());
    const safeDate = date > 0 ? date : Date.now();

    // Recalcul côté serveur pour éviter la falsification des scores
    const score = calculerScore(reussites, erreurs, terminee ? secondesRestantes : 0, niveau);
    const etoiles = terminee ? calculerEtoiles(reussites, erreurs) : 0;

    return {
      game: {
        clientUuid,
        miniJeuId,
        niveau,
        date: safeDate,
        score,
        reussites,
        erreurs,
        duree,
        secondesRestantes,
        etoiles,
        terminee: terminee ? 1 : 0,
        defi: defi ? 1 : 0,
      },
    };
  }

  function validateProfileFields(body, fallback) {
    const pseudo = typeof body.pseudo === 'string'
      ? body.pseudo.trim()
      : (fallback ? fallback.pseudo : '');
    if (pseudo.length < 2 || pseudo.length > 15) {
      return { error: 'Le pseudo doit contenir entre 2 et 15 caractères' };
    }
    const avatar = typeof body.avatar === 'string' && body.avatar.trim().length > 0 && body.avatar.trim().length <= 16
      ? body.avatar.trim()
      : (fallback ? fallback.avatar : '🦊');
    const dateNaissance = Math.max(0, toInt(body.dateNaissance, fallback ? fallback.date_naissance : 0));
    const serieJours = Math.max(0, Math.min(10000, toInt(body.serieJours, fallback ? fallback.serie_jours : 0)));
    const dernierDefiJour = Math.max(-1, toInt(body.dernierDefiJour, fallback ? fallback.dernier_defi_jour : -1));
    return { pseudo, avatar, dateNaissance, serieJours, dernierDefiJour };
  }

  function authenticate(req) {
    const token = extractBearerToken(req);
    if (!token) return null;
    const player = stmts.getPlayerByTokenHash.get(hashToken(token));
    return player || null;
  }

  async function handleRequest(req, res) {
    if (req.method === 'OPTIONS') {
      sendJson(res, 204, {});
      return;
    }

    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname;

    try {
      // ------------------------------------------------ Santé
      if (req.method === 'GET' && pathname === '/api/health') {
        sendJson(res, 200, {
          status: 'ok',
          service: 'memoflash-backend',
          version: API_VERSION,
          database: 'sqlite',
          timestamp: Date.now(),
        });
        return;
      }

      // ------------------------------------------------ Classement public
      if (req.method === 'GET' && pathname === '/api/leaderboard') {
        const miniJeuId = toInt(url.searchParams.get('miniJeuId'), -1);
        const rawLimit = toInt(url.searchParams.get('limit'), 20);
        const limit = Math.max(1, Math.min(100, rawLimit));
        const rows = (miniJeuId >= 0 && miniJeuId < NB_JEUX)
          ? stmts.leaderboardByJeu.all(miniJeuId, miniJeuId, limit)
          : stmts.leaderboardAll.all(limit);
        const entries = rows.map((r, index) => ({
          rang: index + 1,
          clientId: r.clientId,
          pseudo: r.pseudo,
          avatar: r.avatar,
          scoreTotal: r.scoreTotal,
          totalEtoiles: r.totalEtoiles,
          meilleurScore: r.meilleurScore,
          nbParties: r.nbParties,
          serieJours: r.serieJours,
        }));
        sendJson(res, 200, { miniJeuId, entries });
        return;
      }

      // ------------------------------------------------ Inscription joueur
      if (req.method === 'POST' && pathname === '/api/players') {
        const body = await readJsonBody(req);
        const clientId = typeof body.clientId === 'string' ? body.clientId.trim() : '';
        if (!UUID_REGEX.test(clientId)) {
          sendJson(res, 400, { error: 'clientId invalide' });
          return;
        }
        const profile = validateProfileFields(body, null);
        if (profile.error) {
          sendJson(res, 400, { error: profile.error });
          return;
        }

        const existing = stmts.getPlayerByClientId.get(clientId);
        if (existing) {
          const bearer = extractBearerToken(req);
          if (bearer && safeCompareHex(hashToken(bearer), existing.token_hash)) {
            sendJson(res, 200, { player: formatPlayer(existing), token: bearer });
          } else {
            sendJson(res, 409, { error: 'Ce profil existe déjà sur le serveur' });
          }
          return;
        }

        const token = crypto.randomBytes(32).toString('hex');
        const now = Date.now();
        const dateCreation = toInt(body.dateCreation, now);
        const player = runInTransaction(() => {
          const info = stmts.insertPlayer.run(
            clientId,
            hashToken(token),
            profile.pseudo,
            profile.avatar,
            dateCreation > 0 ? dateCreation : now,
            profile.dateNaissance,
            profile.serieJours,
            profile.dernierDefiJour,
            now
          );
          const playerId = Number(info.lastInsertRowid);
          seedPlayerDefaults(playerId);
          return stmts.getPlayerById.get(playerId);
        });

        sendJson(res, 201, { player: formatPlayer(player), token });
        return;
      }

      // Routes protégées par token Bearer
      if (pathname === '/api/players/me'
          || pathname === '/api/games'
          || pathname === '/api/games/sync'
          || pathname.startsWith('/api/games/')
          || pathname === '/api/progression/reset') {
        const player = authenticate(req);
        if (!player) {
          sendJson(res, 401, { error: 'Authentification requise (Bearer token invalide)' });
          return;
        }

        // ------------------------------------------------ Profil courant
        if (req.method === 'GET' && pathname === '/api/players/me') {
          sendJson(res, 200, {
            player: formatPlayer(player),
            progression: formatProgression(player.id),
            badges: formatBadges(player.id),
          });
          return;
        }

        if (req.method === 'PUT' && pathname === '/api/players/me') {
          const body = await readJsonBody(req);
          const profile = validateProfileFields(body, player);
          if (profile.error) {
            sendJson(res, 400, { error: profile.error });
            return;
          }
          stmts.updatePlayer.run(
            profile.pseudo,
            profile.avatar,
            profile.dateNaissance,
            profile.serieJours,
            profile.dernierDefiJour,
            Date.now(),
            player.id
          );
          const updated = stmts.getPlayerById.get(player.id);
          sendJson(res, 200, { player: formatPlayer(updated) });
          return;
        }

        // ------------------------------------------------ Historique des parties
        if (req.method === 'GET' && pathname === '/api/games') {
          const miniJeuId = toInt(url.searchParams.get('miniJeuId'), -1);
          const jours = toInt(url.searchParams.get('jours'), 0);
          const dateLimite = jours > 0 ? Date.now() - jours * JOUR_MS : 0;
          const rows = (miniJeuId >= 0 && miniJeuId < NB_JEUX)
            ? stmts.getGamesByJeuAndDate.all(player.id, miniJeuId, dateLimite)
            : stmts.getGamesByDate.all(player.id, dateLimite);
          sendJson(res, 200, { parties: rows.map(formatGame) });
          return;
        }

        // ------------------------------------------------ Ajout d'une partie
        if (req.method === 'POST' && pathname === '/api/games') {
          const body = await readJsonBody(req);
          const validated = validateGamePayload(body);
          if (validated.error) {
            sendJson(res, 400, { error: validated.error });
            return;
          }
          const g = validated.game;
          const existing = stmts.getGameByUuid.get(g.clientUuid);
          if (existing && existing.player_id !== player.id) {
            sendJson(res, 409, { error: 'Conflit clientUuid' });
            return;
          }

          runInTransaction(() => {
            if (!existing) {
              stmts.insertGame.run(
                player.id,
                g.clientUuid,
                g.miniJeuId,
                g.niveau,
                g.date,
                g.score,
                g.reussites,
                g.erreurs,
                g.duree,
                g.secondesRestantes,
                g.etoiles,
                g.terminee,
                g.defi
              );
              recalculateProgressionAndBadges(player.id);
            }
          });

          const saved = stmts.getGameByUuid.get(g.clientUuid);
          sendJson(res, existing ? 200 : 201, {
            partie: formatGame(saved),
            progression: formatProgression(player.id),
            badges: formatBadges(player.id),
          });
          return;
        }

        // ------------------------------------------------ Synchronisation groupée (Volley)
        if (req.method === 'POST' && pathname === '/api/games/sync') {
          const body = await readJsonBody(req);
          const syncedUuids = [];
          const deletedUuids = [];
          const rejected = [];

          runInTransaction(() => {
            if (body.player && typeof body.player === 'object') {
              const profile = validateProfileFields(body.player, player);
              if (!profile.error) {
                stmts.updatePlayer.run(
                  profile.pseudo,
                  profile.avatar,
                  profile.dateNaissance,
                  profile.serieJours,
                  profile.dernierDefiJour,
                  Date.now(),
                  player.id
                );
              }
            }

            if (Array.isArray(body.deletedUuids)) {
              for (const rawUuid of body.deletedUuids) {
                const uuid = typeof rawUuid === 'string' ? rawUuid.trim() : '';
                if (!UUID_REGEX.test(uuid)) continue;
                stmts.deleteGameOwned.run(player.id, uuid);
                deletedUuids.push(uuid);
              }
            }

            if (Array.isArray(body.parties)) {
              for (const rawGame of body.parties) {
                const validated = validateGamePayload(rawGame);
                if (validated.error) {
                  rejected.push({
                    clientUuid: rawGame && rawGame.clientUuid ? String(rawGame.clientUuid) : '',
                    error: validated.error,
                  });
                  continue;
                }
                const g = validated.game;
                const existing = stmts.getGameByUuid.get(g.clientUuid);
                if (existing && existing.player_id !== player.id) {
                  rejected.push({ clientUuid: g.clientUuid, error: 'Conflit clientUuid' });
                  continue;
                }
                if (!existing) {
                  stmts.insertGame.run(
                    player.id,
                    g.clientUuid,
                    g.miniJeuId,
                    g.niveau,
                    g.date,
                    g.score,
                    g.reussites,
                    g.erreurs,
                    g.duree,
                    g.secondesRestantes,
                    g.etoiles,
                    g.terminee,
                    g.defi
                  );
                }
                syncedUuids.push(g.clientUuid);
              }
            }

            recalculateProgressionAndBadges(player.id);
          });

          const updatedPlayer = stmts.getPlayerById.get(player.id);
          sendJson(res, 200, {
            syncedUuids,
            deletedUuids,
            rejected,
            player: formatPlayer(updatedPlayer),
            progression: formatProgression(player.id),
            badges: formatBadges(player.id),
          });
          return;
        }

        // ------------------------------------------------ Suppression d'une partie
        if (req.method === 'DELETE' && pathname.startsWith('/api/games/')) {
          const clientUuid = decodeURIComponent(pathname.slice('/api/games/'.length));
          if (!UUID_REGEX.test(clientUuid)) {
            sendJson(res, 400, { error: 'clientUuid invalide' });
            return;
          }
          const info = runInTransaction(() => {
            const deleted = stmts.deleteGameOwned.run(player.id, clientUuid);
            recalculateProgressionAndBadges(player.id);
            return deleted;
          });
          if (info.changes === 0) {
            sendJson(res, 404, { error: 'Partie introuvable' });
            return;
          }
          sendJson(res, 200, {
            deleted: true,
            clientUuid,
            progression: formatProgression(player.id),
          });
          return;
        }

        // ------------------------------------------------ Réinitialisation
        if (req.method === 'POST' && pathname === '/api/progression/reset') {
          runInTransaction(() => {
            stmts.deleteAllGames.run(player.id);
            stmts.resetBadges.run(player.id);
            for (let j = 0; j < NB_JEUX; j += 1) {
              for (let n = 1; n <= NB_NIVEAUX; n += 1) {
                stmts.upsertProgression.run(player.id, j, n, n === 1 ? 0 : VERROUILLE, 0);
              }
            }
            stmts.updatePlayerStreak.run(0, -1, Date.now(), player.id);
          });
          sendJson(res, 200, {
            reset: true,
            progression: formatProgression(player.id),
            badges: formatBadges(player.id),
          });
          return;
        }
      }

      sendJson(res, 404, { error: 'Route introuvable' });
    } catch (err) {
      const status = err && err.statusCode ? err.statusCode : 500;
      const message = status >= 500 ? 'Erreur interne du serveur' : err.message;
      if (status >= 500) {
        console.error('[MemoFlash API]', err);
      }
      sendJson(res, status, { error: message });
    }
  }

  const server = http.createServer((req, res) => {
    handleRequest(req, res);
  });

  server.on('close', () => {
    try {
      db.close();
    } catch {
      // Déjà fermée
    }
  });

  return { server, db };
}

if (require.main === module) {
  const port = toInt(process.env.PORT, 3000);
  const host = process.env.HOST || '0.0.0.0';
  const { server } = createServer();
  server.listen(port, host, () => {
    console.log(`MemoFlash API prête sur http://${host}:${port}`);
    console.log(`Émulateur Android : http://10.0.2.2:${port}/api/health`);
  });
}

module.exports = {
  createServer,
  calculerScore,
  calculerEtoiles,
  getTempsLimite,
};
