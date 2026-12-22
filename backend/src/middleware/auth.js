/**
 * Optional Bearer token authentication middleware.
 * When API_AUTH_TOKEN is configured in .env, all /api routes except /api/health require it.
 */
export function requireAuth(req, res, next) {
  const configuredToken = process.env.API_AUTH_TOKEN?.trim();
  if (!configuredToken) {
    return next();
  }

  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Missing Bearer authorization token' });
  }

  const token = header.slice('Bearer '.length).trim();
  if (token !== configuredToken) {
    return res.status(403).json({ error: 'Invalid authorization token' });
  }

  return next();
}
