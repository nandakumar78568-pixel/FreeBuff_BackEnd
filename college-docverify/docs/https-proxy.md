# HTTPS reverse proxy (Caddy) and secure cookies

The compose stack runs [Caddy](https://caddyserver.com/) (free, open source, Apache-2.0) in front
of the Core API. Caddy listens on ports 80 and 443 and forwards to `core-api:8080`.
Config: `infra/Caddyfile`.

## Local run

```bash
cd infra
bash gen-secrets.sh                       # once: writes infra/.env (gitignored)
docker compose --profile full up -d --build
curl -k https://localhost/actuator/health # {"status":"UP"}
```

`https://localhost` uses Caddy's local CA, so the browser shows a warning until you trust its root
certificate once. `gen-secrets.sh` sets `HTTP_PORT=8088` because port 80 is often taken on a
developer machine; HTTPS stays on 443 (`HTTPS_PORT`). On a public server set `HTTP_PORT=80` and
`HTTPS_PORT=443` so certificate checks and redirects work.

```bash
docker compose cp caddy:/data/caddy/pki/authorities/local/root.crt root.crt
# Windows: double-click root.crt -> Install Certificate -> Local Machine -> Trusted Root CAs
# Linux:   sudo cp root.crt /usr/local/share/ca-certificates/docverify-caddy.crt && sudo update-ca-certificates
# macOS:   sudo security add-trusted-cert -d -r trustRoot -k /Library/Keychains/System.keychain root.crt
```

HTTP requests to port 80 (or `HTTP_PORT`) are redirected to HTTPS automatically. Swagger UI
(dev only): https://localhost/swagger-ui.html.

## Production

1. Point a DNS name at the server, for example `api.yourcollege.example`.
2. Set `SITE_ADDRESS=api.yourcollege.example` in the environment / secret store.
3. Open ports 80 and 443 (TCP) and 443 (UDP, for HTTP/3) in the firewall / cloud security group.
4. Caddy gets a Let's Encrypt certificate on first start and renews it automatically. Store
   `/data` and `/config` (volumes `caddy_data`, `caddy_config`) so certificates survive restarts.
5. Remove the published ports of `core-api` (8080) and `ai-service` (8000), or bind them to
   `127.0.0.1`, so only Caddy is reachable from outside. Also keep SeaweedFS (8333), Redis (6379),
   ClamAV (3310) and PostgreSQL (5433) private.
6. Set `WEB_ORIGIN=https://app.yourcollege.example` (the web app origin) so CORS allows only it.

## Secure cookies

The refresh token is sent as an HttpOnly, SameSite=Strict cookie limited to `/api/v1/auth`.
Set `REFRESH_COOKIE_SECURE=true` (the compose default, and the `prod` profile default) so the
browser sends the cookie only over HTTPS. With plain HTTP the cookie is not stored, so logins
only work through Caddy or another HTTPS proxy.

The API reads `X-Forwarded-Proto` / `X-Forwarded-For` from the proxy
(`SERVER_FORWARD_HEADERS_STRATEGY=framework`) to build correct absolute links.

## Upload virus scanning

Caddy needs no change for uploads. ClamAV is part of the `full` profile and scans every upload
(see the "Virus scanning" section in the README).
