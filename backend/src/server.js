import 'dotenv/config';
import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import { initDatabase } from './config/database.js';
import { apiRouter } from './routes/apiRoutes.js';
import { errorHandler, notFoundHandler } from './middleware/errorHandler.js';

initDatabase();

export const app = express();
const PORT = Number(process.env.PORT || 4000);
const HOST = process.env.HOST || '0.0.0.0';

const allowedOrigins = (process.env.CORS_ORIGINS || '')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);

app.use(helmet());
app.use(cors({ origin: allowedOrigins.length > 0 ? allowedOrigins : false }));
app.use(express.json({ limit: '5mb' }));

app.use('/api', apiRouter);
app.use(notFoundHandler);
app.use(errorHandler);

if (process.argv[1] && process.argv[1].endsWith('server.js')) {
  app.listen(PORT, HOST, () => {
    console.log(`SpotIt API server listening on http://${HOST}:${PORT}`);
  });
}
