import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import os from 'node:os';
import path from 'node:path';

process.env.DATABASE_PATH = path.join(os.tmpdir(), `spotit-test-${Date.now()}.sqlite`);

const { app } = await import('../src/server.js');

function request(server, method, urlPath, body) {
  return new Promise((resolve, reject) => {
    const addr = server.address();
    const payload = body ? JSON.stringify(body) : null;
    const req = http.request(
      {
        hostname: '127.0.0.1',
        port: addr.port,
        path: urlPath,
        method,
        headers: payload
          ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(payload) }
          : {}
      },
      (res) => {
        let raw = '';
        res.on('data', (chunk) => { raw += chunk; });
        res.on('end', () => {
          resolve({ status: res.statusCode, body: raw ? JSON.parse(raw) : null });
        });
      }
    );
    req.on('error', reject);
    if (payload) req.write(payload);
    req.end();
  });
}

test('SpotIt Express API sync, backup, conflict detection, and validation', async () => {
  const server = app.listen(0);
  try {
    const health = await request(server, 'GET', '/api/health');
    assert.equal(health.status, 200);
    assert.equal(health.body.status, 'ok');

    // Sync locations
    const locRes = await request(server, 'POST', '/api/locations', {
      locations: [
        { id: 'loc_1', name: 'Home', parentLocationId: null, createdAt: 1000, updatedAt: 1000 },
        { id: 'loc_2', name: 'Bedroom', parentLocationId: 'loc_1', createdAt: 1000, updatedAt: 1000 }
      ]
    });
    assert.equal(locRes.status, 200);
    assert.deepEqual(locRes.body.syncedIds, ['loc_1', 'loc_2']);

    // Sync item
    const itemRes = await request(server, 'POST', '/api/items/sync', {
      lastSyncedAt: 0,
      items: [
        {
          id: 'item_passport',
          name: 'Passport',
          categoryId: 'cat_documents',
          locationId: 'loc_2',
          description: 'Blue folder',
          tags: ['travel', 'id'],
          createdAt: 1000,
          updatedAt: 2000
        }
      ]
    });
    assert.equal(itemRes.status, 200);
    assert.deepEqual(itemRes.body.syncedIds, ['item_passport']);
    assert.equal(itemRes.body.conflicts.length, 0);

    // Conflict detection (older client timestamp rejected into conflicts[])
    const conflictRes = await request(server, 'POST', '/api/items/sync', {
      lastSyncedAt: 0,
      items: [
        {
          id: 'item_passport',
          name: 'Old Passport',
          categoryId: 'cat_documents',
          updatedAt: 1500
        }
      ]
    });
    assert.equal(conflictRes.status, 200);
    assert.equal(conflictRes.body.conflicts.length, 1);
    assert.equal(conflictRes.body.conflicts[0].name, 'Passport');

    // Validation error
    const badRes = await request(server, 'POST', '/api/items/sync', { items: 'not-an-array' });
    assert.equal(badRes.status, 400);

    // GET endpoints
    const getItems = await request(server, 'GET', '/api/items');
    assert.equal(getItems.status, 200);
    assert.equal(getItems.body.length, 1);
    assert.equal(getItems.body[0].name, 'Passport');

    const getLocations = await request(server, 'GET', '/api/locations');
    assert.equal(getLocations.status, 200);
    assert.equal(getLocations.body.length, 2);

    // Backup endpoint
    const backupRes = await request(server, 'POST', '/api/backup', {
      exportedAt: Date.now(),
      items: getItems.body,
      locations: getLocations.body
    });
    assert.equal(backupRes.status, 201);
    assert.ok(backupRes.body.backupId.startsWith('bkp_'));
    assert.equal(backupRes.body.savedItems, 1);
    assert.equal(backupRes.body.savedLocations, 2);

    // Unknown route
    const notFound = await request(server, 'GET', '/api/does-not-exist');
    assert.equal(notFound.status, 404);

    // Device token registration
    const devRes = await request(server, 'POST', '/api/devices/register', {
      token: 'fcm_test_token_123456',
      platform: 'android'
    });
    assert.equal(devRes.status, 201);
    assert.equal(devRes.body.registered, true);
  } finally {
    server.close();
  }
});

test('SpotIt Express API enforces Bearer auth when API_AUTH_TOKEN is configured', async () => {
  process.env.API_AUTH_TOKEN = 'test_secret_token_xyz';
  const server = app.listen(0);
  try {
    // Health check stays open
    const health = await request(server, 'GET', '/api/health');
    assert.equal(health.status, 200);

    // Missing token -> 401
    const unauth = await request(server, 'GET', '/api/items');
    assert.equal(unauth.status, 401);

    // Wrong token -> 403
    const forbidden = await new Promise((resolve, reject) => {
      const addr = server.address();
      const req = http.request(
        {
          hostname: '127.0.0.1',
          port: addr.port,
          path: '/api/items',
          method: 'GET',
          headers: { Authorization: 'Bearer wrong_token' }
        },
        (res) => {
          res.resume();
          res.on('end', () => resolve({ status: res.statusCode }));
        }
      );
      req.on('error', reject);
      req.end();
    });
    assert.equal(forbidden.status, 403);

    // Valid token -> 200
    const authed = await new Promise((resolve, reject) => {
      const addr = server.address();
      const req = http.request(
        {
          hostname: '127.0.0.1',
          port: addr.port,
          path: '/api/items',
          method: 'GET',
          headers: { Authorization: 'Bearer test_secret_token_xyz' }
        },
        (res) => {
          res.resume();
          res.on('end', () => resolve({ status: res.statusCode }));
        }
      );
      req.on('error', reject);
      req.end();
    });
    assert.equal(authed.status, 200);
  } finally {
    delete process.env.API_AUTH_TOKEN;
    server.close();
  }
});
