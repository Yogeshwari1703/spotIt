import crypto from 'node:crypto';
import { db } from '../config/database.js';

function mapItemRow(row) {
  return {
    id: row.id,
    name: row.name,
    categoryId: row.category_id,
    locationId: row.location_id,
    boxId: row.box_id,
    description: row.description,
    imagePaths: JSON.parse(row.image_paths || '[]'),
    tags: JSON.parse(row.tags || '[]'),
    accessCount: row.access_count,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
    isDeleted: Boolean(row.is_deleted)
  };
}

function mapLocationRow(row) {
  return {
    id: row.id,
    name: row.name,
    parentLocationId: row.parent_location_id,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
    isDeleted: Boolean(row.is_deleted)
  };
}

export function getAllItems() {
  const rows = db.prepare('SELECT * FROM items WHERE is_deleted = 0 ORDER BY updated_at DESC').all();
  return rows.map(mapItemRow);
}

export function syncItems(incomingItems = [], lastSyncedAt = 0) {
  const syncedIds = [];
  const conflicts = [];

  const getExisting = db.prepare('SELECT * FROM items WHERE id = ?');
  const upsert = db.prepare(`
    INSERT INTO items (
      id, name, category_id, location_id, box_id, description,
      image_paths, tags, access_count, created_at, updated_at, is_deleted
    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    ON CONFLICT(id) DO UPDATE SET
      name = excluded.name,
      category_id = excluded.category_id,
      location_id = excluded.location_id,
      box_id = excluded.box_id,
      description = excluded.description,
      image_paths = excluded.image_paths,
      tags = excluded.tags,
      access_count = excluded.access_count,
      updated_at = excluded.updated_at,
      is_deleted = excluded.is_deleted
  `);

  for (const item of incomingItems) {
    const existing = getExisting.get(item.id);
    if (existing && existing.updated_at > item.updatedAt) {
      conflicts.push(mapItemRow(existing));
      continue;
    }
    upsert.run(
      item.id,
      item.name,
      item.categoryId,
      item.locationId ?? null,
      item.boxId ?? null,
      item.description ?? '',
      JSON.stringify(Array.isArray(item.imagePaths) ? item.imagePaths : []),
      JSON.stringify(Array.isArray(item.tags) ? item.tags : []),
      Number(item.accessCount || 0),
      Number(item.createdAt || Date.now()),
      Number(item.updatedAt || Date.now()),
      item.isDeleted ? 1 : 0
    );
    syncedIds.push(item.id);
  }

  const serverItems = db
    .prepare('SELECT * FROM items WHERE updated_at > ? ORDER BY updated_at DESC')
    .all(Number(lastSyncedAt || 0))
    .map(mapItemRow);

  return {
    syncedIds,
    conflicts,
    serverItems,
    serverTimestamp: Date.now()
  };
}

export function getAllLocations() {
  const rows = db.prepare('SELECT * FROM locations WHERE is_deleted = 0 ORDER BY name ASC').all();
  return rows.map(mapLocationRow);
}

export function syncLocations(incomingLocations = []) {
  const syncedIds = [];
  const getExisting = db.prepare('SELECT * FROM locations WHERE id = ?');
  const upsert = db.prepare(`
    INSERT INTO locations (id, name, parent_location_id, created_at, updated_at, is_deleted)
    VALUES (?, ?, ?, ?, ?, ?)
    ON CONFLICT(id) DO UPDATE SET
      name = excluded.name,
      parent_location_id = excluded.parent_location_id,
      updated_at = excluded.updated_at,
      is_deleted = excluded.is_deleted
  `);

  for (const loc of incomingLocations) {
    const existing = getExisting.get(loc.id);
    const incomingUpdatedAt = Number(loc.updatedAt || Date.now());
    if (existing && existing.updated_at > incomingUpdatedAt) {
      continue;
    }
    upsert.run(
      loc.id,
      loc.name,
      loc.parentLocationId ?? null,
      Number(loc.createdAt || Date.now()),
      incomingUpdatedAt,
      loc.isDeleted ? 1 : 0
    );
    syncedIds.push(loc.id);
  }

  return {
    syncedIds,
    serverLocations: getAllLocations(),
    serverTimestamp: Date.now()
  };
}

export function createBackup(payload) {
  const backupId = `bkp_${crypto.randomUUID().slice(0, 12)}`;
  const items = Array.isArray(payload.items) ? payload.items : [];
  const locations = Array.isArray(payload.locations) ? payload.locations : [];
  const now = Date.now();

  if (locations.length > 0) syncLocations(locations);
  if (items.length > 0) syncItems(items, 0);

  db.prepare(`
    INSERT INTO backups (id, payload, saved_items, saved_locations, created_at)
    VALUES (?, ?, ?, ?, ?)
  `).run(backupId, JSON.stringify(payload), items.length, locations.length, now);

  return {
    backupId,
    savedItems: items.length,
    savedLocations: locations.length,
    timestamp: now
  };
}

export function registerDevice({ token, platform = 'android', appVersion = '1.0.0' }) {
  db.prepare(`
    INSERT INTO devices (token, platform, app_version, registered_at)
    VALUES (?, ?, ?, ?)
    ON CONFLICT(token) DO UPDATE SET
      platform = excluded.platform,
      app_version = excluded.app_version,
      registered_at = excluded.registered_at
  `).run(token, platform, appVersion, Date.now());

  return { registered: true, message: 'Device token registered successfully' };
}
