import {
  createBackup,
  getAllItems,
  getAllLocations,
  registerDevice,
  syncItems,
  syncLocations
} from '../services/syncService.js';

export function healthCheck(req, res) {
  res.status(200).json({ status: 'ok', timestamp: Date.now() });
}

export function listItems(req, res) {
  res.status(200).json(getAllItems());
}

export function handleSyncItems(req, res) {
  const { items, lastSyncedAt } = req.body || {};
  if (!Array.isArray(items)) {
    return res.status(400).json({ error: '`items` must be an array' });
  }
  for (const item of items) {
    if (!item?.id || !item?.name || !item?.categoryId) {
      return res.status(400).json({
        error: 'Each item must include non-empty id, name, and categoryId'
      });
    }
  }
  const result = syncItems(items, lastSyncedAt);
  return res.status(200).json(result);
}

export function listLocations(req, res) {
  res.status(200).json(getAllLocations());
}

export function handleSyncLocations(req, res) {
  const { locations } = req.body || {};
  if (!Array.isArray(locations)) {
    return res.status(400).json({ error: '`locations` must be an array' });
  }
  for (const loc of locations) {
    if (!loc?.id || !loc?.name) {
      return res.status(400).json({
        error: 'Each location must include non-empty id and name'
      });
    }
  }
  const result = syncLocations(locations);
  return res.status(200).json(result);
}

export function handleBackup(req, res) {
  const body = req.body || {};
  if (!Array.isArray(body.items) || !Array.isArray(body.locations)) {
    return res.status(400).json({
      error: 'Backup payload must include `items` and `locations` arrays'
    });
  }
  const summary = createBackup(body);
  return res.status(201).json(summary);
}

export function handleRegisterDevice(req, res) {
  const { token, platform, appVersion } = req.body || {};
  if (!token || typeof token !== 'string' || token.trim().length < 8) {
    return res.status(400).json({ error: 'A valid device FCM token is required' });
  }
  const result = registerDevice({
    token: token.trim(),
    platform: platform || 'android',
    appVersion: appVersion || '1.0.0'
  });
  return res.status(201).json(result);
}
