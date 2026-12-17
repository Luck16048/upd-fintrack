// Upload plików do Azure Blob Storage (L7).
// Backend nie przyjmuje pliku - wydaje krótkotrwały link SAS, a przeglądarka wysyła plik prosto do magazynu.
import path from 'node:path';
import { randomUUID } from 'node:crypto';
import { Router } from 'express';
import { BlobServiceClient, BlobSASPermissions } from '@azure/storage-blob';

const ALLOWED = new Set(['.jpg', '.jpeg', '.png', '.pdf']);

export function createUploadRouter({
  connectionString = process.env.STORAGE_CONNECTION_STRING,
  containerName = process.env.UPLOAD_CONTAINER ?? 'uploads',
  publicBlobBase = process.env.PUBLIC_BLOB_BASE, // np. http://localhost:10000 przy Azurite w docker compose
} = {}) {
  const router = Router();

  router.post('/sas', async (req, res, next) => {
    if (!connectionString) {
      return res.status(503).json({ error: 'Magazyn plików nie jest skonfigurowany' });
    }
    const { fileName, contentType } = req.body ?? {};
    const ext = path.extname(String(fileName ?? '')).toLowerCase();
    if (!ALLOWED.has(ext)) {
      return res.status(400).json({ error: `Dozwolone pliki: ${[...ALLOWED].join(', ')}` });
    }
    try {
      const container = BlobServiceClient.fromConnectionString(connectionString).getContainerClient(containerName);
      await container.createIfNotExists();
      const blobName = `${req.user.uid}/${randomUUID()}${ext}`;
      let uploadUrl = await container.getBlockBlobClient(blobName).generateSasUrl({
        permissions: BlobSASPermissions.parse('cw'),
        expiresOn: new Date(Date.now() + 10 * 60 * 1000),
        contentType,
      });
      if (publicBlobBase) {
        const url = new URL(uploadUrl);
        const base = new URL(publicBlobBase);
        url.protocol = base.protocol;
        url.host = base.host;
        uploadUrl = url.toString();
      }
      return res.json({ uploadUrl, blobName });
    } catch (err) {
      return next(err);
    }
  });

  return router;
}
