# rg-infra3

Infrastructure 3 retake project. Roel Gjura, ACS201.

https://rg-infra3.duckdns.org

Two applications behind one reverse proxy on one domain, routed by path. The
DuckDNS record points at 127.0.0.1, so the project runs on any machine without
configuration changes.

## Running

```bash
docker compose up -d --build
```

`.env` is included in the repository, so nothing needs to be set up first.

First start takes a few minutes: Caddy is compiled from source, Maven builds
the Spring application, and Caddy requests a certificate before HTTPS
responds. Later restarts are immediate.

Full reset:

```bash
docker compose down -v
docker system prune -a -f
docker builder prune -af
docker compose up -d --build
```

## Services

| URL | Container | Description |
|---|---|---|
| `/` | (none) | Landing page, static files served by Caddy |
| `/menu/` | `rg-belroys` | Cocktail costing tool for BelRoy's. Written by me. |
| `/reader/` | `rg-shiori` | Bookmark manager. Third party, reused as is. |

Also running: `rg-postgres` (one container, a separate database per
application) and `rg-redis` (caches the public menu).

## Networks

`rg-edge` carries traffic from Caddy to the applications. `rg-data` carries
traffic from the applications to Postgres and Redis.

Caddy is not attached to `rg-data` and cannot resolve `rg-postgres`, so a
compromised proxy has no route to the database. The two applications are on
both networks and connect the segments.

## Stack decisions

**Caddy instead of nginx.** ACME support is built into the server, so the
stack needs no Certbot container and no renewal cron job.

**ZeroSSL instead of Let's Encrypt.** Requires one `acme_ca` directive and EAB
credentials, which ZeroSSL needs at registration and Let's Encrypt does not.

**DNS-01 instead of HTTP-01.** The domain resolves to 127.0.0.1, so a CA
cannot reach the host for HTTP validation. Caddy proves ownership by writing a
TXT record through the DuckDNS API instead. DNS providers are compiled into
Caddy rather than loaded at runtime, so `caddy/Dockerfile` builds a custom
binary with xcaddy.

Two deviations from the class stack: reverse proxy and certificate authority.
Removing Certbot follows from the proxy choice rather than being a third
decision.

**Redis** caches the guest menu only. It is read heavy and identical for every
visitor. Staff pages are not cached, because stale prices there would be worse
than a slower page.

## Path handling

The two applications need opposite configuration:

- `/menu/` uses `handle`, keeping the prefix, because Spring's
  `context-path=/menu` means the application expects it.
- `/reader/` uses `handle_path`, stripping the prefix, because Shiori serves
  at its own root but writes `/reader/` into its `<base href>`.

If this is reversed the page returns HTTP 200 but renders blank: the
application answers unknown paths with its index page, so stylesheets and
scripts arrive as `text/html`. The diagnostic is `content-type`, not the
status code.

## Implementation notes

- Postgres reads `POSTGRES_USER` and `POSTGRES_PASSWORD`, and runs the scripts
  in `db/init/`, only when the data directory is empty. Changing them later
  has no effect until `docker volume rm rg-pgdata`.
- A restart policy can hide a failed init script: the container exits,
  restarts against a now populated volume, skips initialisation, and appears
  healthy.
- Bind mounts use the `:Z` suffix for SELinux relabelling. The suffix is
  ignored on hosts without SELinux.
- Docker object names use hyphens (`rg-postgres`); database identifiers use
  underscores (`rg_app`). Hyphens are not valid in unquoted SQL identifiers.
- Spring Boot 4.1 ships Jackson 3, so `GenericJackson2JsonRedisSerializer` is
  not available. The Redis serializer is configured with concrete types.

## Configuration

All configuration is in `.env`: domain, ACME email, DuckDNS token, ZeroSSL EAB
credentials, and the database and Redis passwords. Nothing is hardcoded in a
Dockerfile or properties file.

`.env` is committed because the project must start with a single command and
no preparation. In a normal deployment it would be excluded from version
control, with a `.env.example` documenting the variable names and real values
supplied by a secrets manager. These credentials are rotated after grading.


## Known issues

- The staff pages have no authentication. Anyone able to reach the domain can
  edit prices. Spring Security was out of scope for this assignment.
- A failed cache eviction can serve stale menu data until the 10 minute TTL
  expires.
- Traffic between Caddy and the applications is plain HTTP inside `rg-edge`.


## Documentation

Full design documentation is in `docs/`, together with the architecture
diagram.