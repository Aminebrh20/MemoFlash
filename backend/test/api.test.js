/*
 * Projet : MémoFlash - Tests d'intégration de l'API REST
 * Fichier : backend/test/api.test.js
 * Description : Vérifie santé, auth par token, recalcul des scores, sync idempotente, suppression, reset et classement
 */
'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const { createServer, calculerScore, calculerEtoiles } = require('../server');

async function startTestServer() {
  const { server } = createServer({ dbPath: ':memory:' });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;
  return { server, baseUrl };
}

async function jsonRequest(baseUrl, path, options = {}) {
  const headers = { Accept: 'application/json', ...(options.headers || {}) };
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${baseUrl}${path}`, {
    method: options.method || 'GET',
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  });
  const data = await res.json();
  return { status: res.status, data };
}

test('health endpoint returns ok and sqlite', async () => {
  const { server, baseUrl } = await startTestServer();
  try {
    const res = await jsonRequest(baseUrl, '/api/health');
    assert.equal(res.status, 200);
    assert.equal(res.data.status, 'ok');
    assert.equal(res.data.database, 'sqlite');
  } finally {
    server.close();
  }
});

test('full lifecycle: register, auth, sync, recompute score, leaderboard, delete, reset', async () => {
  const { server, baseUrl } = await startTestServer();
  try {
    // 1. Non authentifié -> 401
    const unauth = await jsonRequest(baseUrl, '/api/players/me');
    assert.equal(unauth.status, 401);

    // 2. Inscription joueur 1
    const p1 = await jsonRequest(baseUrl, '/api/players', {
      method: 'POST',
      body: { clientId: 'player-uuid-1111', pseudo: 'Amine', avatar: '🦊', dateNaissance: 0 },
    });
    assert.equal(p1.status, 201);
    assert.ok(p1.data.token);
    const auth1 = { Authorization: `Bearer ${p1.data.token}` };

    // 3. Duplicate clientId sans token -> 409 (anti-prise de contrôle)
    const hijack = await jsonRequest(baseUrl, '/api/players', {
      method: 'POST',
      body: { clientId: 'player-uuid-1111', pseudo: 'Hacker', avatar: '🐙' },
    });
    assert.equal(hijack.status, 409);

    // 4. Sync groupée avec score falsifié (ignoré, recalculé serveur)
    const sync1 = await jsonRequest(baseUrl, '/api/games/sync', {
      method: 'POST',
      headers: auth1,
      body: {
        player: { pseudo: 'Amine', avatar: '🦊', serieJours: 2, dernierDefiJour: 20000 },
        parties: [
          {
            clientUuid: 'game-uuid-0001',
            miniJeuId: 0,
            niveau: 1,
            date: Date.now() - 1000,
            score: 999999, // ignoré côté serveur
            reussites: 3,
            erreurs: 0,
            duree: 18,
            secondesRestantes: 20,
            terminee: true,
            defi: false,
          },
          {
            clientUuid: 'game-uuid-0002',
            miniJeuId: 3,
            niveau: 1,
            date: Date.now(),
            reussites: 18,
            erreurs: 2,
            duree: 25,
            secondesRestantes: 5,
            terminee: true,
            defi: true,
          },
        ],
        deletedUuids: [],
      },
    });
    assert.equal(sync1.status, 200);
    assert.deepEqual(sync1.data.syncedUuids, ['game-uuid-0001', 'game-uuid-0002']);
    assert.equal(sync1.data.rejected.length, 0);

    // Vérifie le recalcul du score côté serveur et le déblocage du niveau 2 de Paires
    const gamesRes = await jsonRequest(baseUrl, '/api/games?miniJeuId=0', { headers: auth1 });
    assert.equal(gamesRes.status, 200);
    assert.equal(gamesRes.data.parties.length, 1);
    const expectedScore = calculerScore(3, 0, 20, 1);
    assert.equal(gamesRes.data.parties[0].score, expectedScore);
    assert.equal(gamesRes.data.parties[0].etoiles, calculerEtoiles(3, 0));

    const pairesLvl2 = sync1.data.progression.find((r) => r.miniJeuId === 0 && r.niveau === 2);
    assert.equal(pairesLvl2.etoiles, 0); // débloqué

    // Badge "Premier pas" (1), "Perfectionniste" (2) et "Œil de lynx" (4) obtenus
    const obtainedIds = sync1.data.badges.filter((b) => b.dateObtention > 0).map((b) => b.id);
    assert.ok(obtainedIds.includes(1));
    assert.ok(obtainedIds.includes(2));
    assert.ok(obtainedIds.includes(4));

    // 5. Idempotence : renvoyer la même partie ne la duplique pas
    const syncDup = await jsonRequest(baseUrl, '/api/games/sync', {
      method: 'POST',
      headers: auth1,
      body: {
        parties: [
          {
            clientUuid: 'game-uuid-0001',
            miniJeuId: 0,
            niveau: 1,
            date: Date.now(),
            reussites: 3,
            erreurs: 0,
            duree: 18,
            secondesRestantes: 20,
            terminee: true,
          },
        ],
      },
    });
    assert.equal(syncDup.status, 200);
    const gamesAfterDup = await jsonRequest(baseUrl, '/api/games?miniJeuId=0', { headers: auth1 });
    assert.equal(gamesAfterDup.data.parties.length, 1);

    // 6. Joueur 2 avec un meilleur score -> premier du classement
    const p2 = await jsonRequest(baseUrl, '/api/players', {
      method: 'POST',
      body: { clientId: 'player-uuid-2222', pseudo: 'Yassine', avatar: '🦉' },
    });
    const auth2 = { Authorization: `Bearer ${p2.data.token}` };
    await jsonRequest(baseUrl, '/api/games', {
      method: 'POST',
      headers: auth2,
      body: {
        clientUuid: 'game-uuid-yassine-1',
        miniJeuId: 0,
        niveau: 10,
        reussites: 18,
        erreurs: 0,
        duree: 45,
        secondesRestantes: 30,
        terminee: true,
      },
    });

    const lb = await jsonRequest(baseUrl, '/api/leaderboard?miniJeuId=0&limit=10');
    assert.equal(lb.status, 200);
    assert.equal(lb.data.entries.length, 2);
    assert.equal(lb.data.entries[0].pseudo, 'Yassine');
    assert.equal(lb.data.entries[0].rang, 1);
    assert.equal(lb.data.entries[1].pseudo, 'Amine');

    // 7. Suppression d'une partie -> recalcul et reverrouillage du niveau 2
    const del = await jsonRequest(baseUrl, '/api/games/game-uuid-0001', {
      method: 'DELETE',
      headers: auth1,
    });
    assert.equal(del.status, 200);
    const relocked = del.data.progression.find((r) => r.miniJeuId === 0 && r.niveau === 2);
    assert.equal(relocked.etoiles, -1);

    // 8. Suppression groupée via sync d'une partie appartenant à autrui ne la supprime pas
    await jsonRequest(baseUrl, '/api/games/sync', {
      method: 'POST',
      headers: auth1,
      body: { deletedUuids: ['game-uuid-yassine-1'] },
    });
    const yassineGames = await jsonRequest(baseUrl, '/api/games', { headers: auth2 });
    assert.equal(yassineGames.data.parties.length, 1);

    // 9. Réinitialisation du joueur 1
    const reset = await jsonRequest(baseUrl, '/api/progression/reset', {
      method: 'POST',
      headers: auth1,
    });
    assert.equal(reset.status, 200);
    assert.equal(reset.data.reset, true);
    assert.ok(reset.data.badges.every((b) => b.dateObtention === 0));
    const afterReset = await jsonRequest(baseUrl, '/api/games', { headers: auth1 });
    assert.equal(afterReset.data.parties.length, 0);
  } finally {
    server.close();
  }
});
