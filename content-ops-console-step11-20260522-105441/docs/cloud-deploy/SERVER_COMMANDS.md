# Server Commands

These commands finish Step 11 after the deployment zip is uploaded to the
server. Replace only paths when your server uses a different release directory.

## 1. Unpack

```bash
cd /tmp
unzip content-ops-console-step11.zip -d content-ops-console-step11
sudo mkdir -p /opt/content-ops-console
sudo rsync -a content-ops-console-step11/ /opt/content-ops-console/
sudo chown -R www-data:www-data /opt/content-ops-console
```

## 2. Configure BFF

```bash
sudo cp /opt/content-ops-console/services/bff/.env.example /opt/content-ops-console/services/bff/.env
sudo nano /opt/content-ops-console/services/bff/.env
```

For the first public demo, use:

```bash
PORT=3002
NODE_ENV=production
BFF_MODE=real
REAL_BACKEND_BASE_URL=http://127.0.0.1
HEALTH_PROXY_TIMEOUT_MS=3000
ADMIN_API_SECRET=
BFF_SESSION_SECRET=
```

If the real backend is not ready on the server, temporarily set
`BFF_MODE=mock` so the public page can still open safely.

## 3. Install BFF Dependencies

```bash
cd /opt/content-ops-console/services/bff
sudo npm ci --omit=dev
```

## 4. Start BFF

```bash
sudo cp /opt/content-ops-console/docs/cloud-deploy/content-ops-bff.service /etc/systemd/system/content-ops-bff.service
sudo systemctl daemon-reload
sudo systemctl enable --now content-ops-bff
sudo systemctl status content-ops-bff --no-pager
```

## 5. Configure Nginx

Copy the two `location` blocks from:

```text
/opt/content-ops-console/docs/cloud-deploy/nginx-content-ops.conf
```

into the existing server block, then run:

```bash
sudo nginx -t
sudo systemctl reload nginx
```

## 6. Acceptance

```bash
curl http://127.0.0.1:3002/api/health
curl http://127.0.0.1/ops-api/health
```

Then open these URLs in a phone browser:

```text
http://your-server/ops-api/health
http://your-server/ops-console/
```
