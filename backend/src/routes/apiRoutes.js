import { Router } from 'express';
import {
  handleBackup,
  handleRegisterDevice,
  handleSyncItems,
  handleSyncLocations,
  healthCheck,
  listItems,
  listLocations
} from '../controllers/syncController.js';
import { requireAuth } from '../middleware/auth.js';

export const apiRouter = Router();

apiRouter.get('/health', healthCheck);

// Protected optional sync routes (enforced whenever API_AUTH_TOKEN is set in .env)
apiRouter.get('/items', requireAuth, listItems);
apiRouter.post('/items/sync', requireAuth, handleSyncItems);

apiRouter.get('/locations', requireAuth, listLocations);
apiRouter.post('/locations', requireAuth, handleSyncLocations);

apiRouter.post('/backup', requireAuth, handleBackup);
apiRouter.post('/devices/register', requireAuth, handleRegisterDevice);
