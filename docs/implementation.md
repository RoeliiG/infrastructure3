---
title: "Infrastructure 3 - Implementation Document"
subtitle: "rg-infra3: multi-container stack behind a TLS reverse proxy"
author: "Roel Gjura, ACS201"
date: "August 2026"
---

\newpage

# 1. Design

## Technical information

| Item | Value |
|---|---|
| Domain | `rg-infra3.duckdns.org` (DuckDNS A record, pointed at 127.0.0.1) |
| Host | AlmaLinux 10.1, VMware Workstation VM, 4 vCPU, 8 GB RAM, 40 GB LVM disk |
| Container runtime | Docker CE 28.x, Compose v5.4.0, Buildx v0.36.1 |
| Reverse proxy | Caddy 2, custom build with the `caddy-dns/duckdns` provider |
| Certificate authority | ZeroSSL, ACME with External Account Binding |
| Challenge type | DNS-01 through the DuckDNS API |
| Own application | `rg-belroys`: Spring Boot 4.1, Java 21, Thymeleaf, served at `/menu/` |
| Reused application | `rg-shiori`: go-shiori bookmark manager, served at `/reader/` |
| Database | PostgreSQL 17 alpine, one container, one database per application |
| Cache | Redis 7 alpine, caches the public menu only |
| Networks | `rg-edge` (proxy to applications), `rg-data` (applications to database and cache) |
| Routing | Path based, single domain, single certificate |
| Security | No published ports except 80 and 443; database and cache unreachable from the proxy; all credentials injected as environment variables; SELinux left enforcing |

## Deviations from the class stack

The brief requires at least two components to differ from the stack used in class.

| Class stack | This project | Different |
|---|---|---|
| Nginx | Caddy | Yes |
| Let's Encrypt | ZeroSSL | Yes |
| Certbot | Caddy built-in ACME client | Consequence of the proxy choice |
| DuckDNS | DuckDNS | No |

Two independent deviations, which satisfies the requirement. Removing Certbot
is listed as a consequence rather than a third deviation, because it follows
directly from choosing Caddy rather than being a separate decision.

## References

- Caddy documentation: https://caddyserver.com/docs/
- caddy-dns/duckdns provider: https://github.com/caddy-dns/duckdns
- ZeroSSL ACME and EAB: https://zerossl.com/documentation/acme/
- Shiori: https://github.com/go-shiori/shiori
- PostgreSQL official image: https://hub.docker.com/_/postgres
- Spring Boot reference: https://spring.io/projects/spring-boot

## Planned tasks

| Task | Description |
|---|---|
| Task 1 | Prepare the AlmaLinux VM: expand storage, install Docker CE, verify the runtime |
| Task 2 | Set up the repository, SSH keys, and VS Code Remote-SSH working against the VM |
| Task 3 | Register the DuckDNS domain and the ZeroSSL ACME account with EAB credentials |
| Task 4 | Build a custom Caddy image with the DuckDNS DNS provider compiled in |
| Task 5 | Obtain a valid certificate over the DNS-01 challenge and serve the landing page |
| Task 6 | Add PostgreSQL with a separate database per application |
| Task 7 | Split the stack into two networks and verify the proxy has no route to the database |
| Task 8 | Deploy the reused application (Shiori) on `/reader/` |
| Task 9 | Build and deploy the own application (Spring Boot) on `/menu/` with a multi-stage image |
| Task 10 | Add Redis as a non-relational cache for the public menu, with graceful degradation |
| Task 11 | Write the landing page and the documentation, and test a clean rebuild |

## Test plan

| Test scenario | Expected result |
|---|---|
| HTTPS on the domain | HTTP 200, certificate issued by ZeroSSL, trusted by the system store |
| Landing page at `/` | Served from disk by Caddy, `server: Caddy`, no `via` header |
| Own application at `/menu/` | HTTP 200, proxied, `via: 1.1 Caddy` |
| Reused application at `/reader/` | HTTP 200, proxied, application UI renders with styling |
| Database separation | Two databases present, owned by the project role |
| Network segmentation | No container attached to both `rg-edge` and `rg-data` except the applications |
| Own application persistence | Tables created by the application, readable with `psql` |
| Cache hit | Keys present in Redis after a request to `/menu/`, hit counter increases |
| Cache outage | `/menu/` still returns HTTP 200 with Redis stopped |
| Certificate renewal | Renewal information present in the Caddy log, no manual step required |
| Clean rebuild | Stack builds and runs from an unpacked archive on a machine with no cached images |

\newpage

# 2. Implementation

## Architecture

![Architecture of the rg-infra3 stack](img/rg-infra3_stack_with_Redis.png)

Traffic enters at `rg-caddy`, the only container publishing ports. Caddy
terminates TLS and routes by path: `/` is served from a bind mount by its file
server, `/menu/` and `/reader/` are proxied to the two applications. The
applications sit on both networks and are the only route between them.
PostgreSQL and Redis publish no ports at all.

## Task 1: Prepare the virtual machine

The VM was created with a 20 GB disk, which is not enough once a Go toolchain,
a Maven dependency cache and four images are present. The virtual disk was
expanded to 40 GB in VMware, then grown inside Linux while mounted:

```bash
sudo dnf -y install cloud-utils-growpart
sudo growpart /dev/nvme0n1 3     # grow the partition
sudo pvresize /dev/nvme0n1p3     # LVM physical volume
sudo lvextend -l +100%FREE /dev/almalinux/root
sudo xfs_growfs /                # XFS filesystem
```

No reboot and no unmounting were required, which is the practical benefit of
LVM. Memory was raised to 8 GB and the VM given 4 vCPUs, mainly for the Maven
build.

![VM hardware configuration](img/clean-vm.png)

Docker CE was then installed from Docker's own repository. AlmaLinux ships
Podman by default, which provides a conflicting `docker` command, so it was
removed first:

```bash
sudo dnf -y remove podman buildah runc podman-docker
sudo dnf config-manager addrepo --from-repofile=https://download.docker.com/linux/centos/docker-ce.repo
sudo dnf -y install docker-ce docker-ce-cli containerd.io \
                    docker-buildx-plugin docker-compose-plugin kernel-modules-extra
sudo systemctl enable --now docker
sudo usermod -aG docker $USER
```

![Docker runtime verified](img/clean-docker.png)

## Task 2: Repository and remote development

VS Code on the Windows host connects to the VM over Remote-SSH, so the editor
runs on Windows while the files, the terminal and Docker are all inside the VM.
This avoids the file permission and line ending problems that come from editing
through a shared folder.

![SSH key authentication and Remote-SSH host configuration](img/vs-vm-connect.png)

## Task 3: Domain and certificate authority

A DuckDNS domain was registered and its A record set to 127.0.0.1, so the
project resolves to whichever machine opens it. A ZeroSSL account was created
and EAB credentials generated. ZeroSSL requires these on ACME account
registration; Let's Encrypt does not, which is the practical difference between
the two providers from a configuration point of view.

## Task 4: Custom Caddy image

DNS provider support in Caddy is compiled in rather than loaded at runtime, so
the official image cannot talk to DuckDNS. `caddy/Dockerfile` uses `xcaddy` to
rebuild Caddy with the provider linked in, in a multi-stage build:

```dockerfile
FROM caddy:2-builder-alpine AS builder
RUN xcaddy build --with github.com/caddy-dns/duckdns

FROM caddy:2-alpine
COPY --from=builder /usr/bin/caddy /usr/bin/caddy
```

The builder stage carries a full Go toolchain of roughly 800 MB; the final
image keeps only the compiled binary and stays near 50 MB.

## Task 5: Certificate over DNS-01

The Caddyfile global block selects ZeroSSL, supplies the EAB credentials, and
sets the DNS challenge. All values come from environment variables:

```
{
	email {$ACME_EMAIL}
	acme_ca https://acme.zerossl.com/v2/DV90
	acme_eab {
		key_id {$ZEROSSL_EAB_KID}
		mac_key {$ZEROSSL_EAB_HMAC}
	}
	acme_dns duckdns {$DUCKDNS_TOKEN}
}
```

On first start Caddy registered an ACME account with ZeroSSL, solved the
DNS-01 challenge by writing a TXT record through the DuckDNS API, and obtained
the certificate. The log also records ACME Renewal Information, which is the
mechanism behind unattended renewal.

![Caddy startup and TLS management](img/caddy-logs.png)

## Task 6: Database with one schema per application

The official PostgreSQL image creates the database named in `POSTGRES_DB`
automatically. A script in `/docker-entrypoint-initdb.d` creates the second:

```bash
#!/bin/bash
set -e
: "${SHIORI_DB:?SHIORI_DB is not set}"
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
	CREATE DATABASE ${SHIORI_DB};
EOSQL
```

The guard on the first line was added after the failure described in section
2.12. The two applications therefore share a database server but not a schema,
which the brief permits.

## Task 7: Network segmentation

`rg-caddy` joins `rg-edge` only. `rg-postgres` and `rg-redis` join `rg-data`
only. The two applications join both and are the only path between the
segments. This is enforced by Docker network membership rather than by firewall
rules: Caddy cannot even resolve `rg-postgres`, because Docker's embedded DNS
only answers for networks a container has joined.

![Databases and network membership](img/network-segmentation.png)

## Task 8: Reused application

Shiori was chosen as the reused end-user application: a self-hosted bookmark
manager, unrelated to a cocktail costing tool in every respect, configured
entirely through environment variables, and able to run behind a reverse proxy
subpath. Administrative tools such as Adminer or a monitoring dashboard were
excluded, since the brief requires end-user software.

![Shiori running at /reader/](img/shiori-bookmark-manager.png)

## Task 9: Own application

`rg-belroys` is a cocktail costing tool for the bar I work at. Bottles carry a
purchase price and volume, drinks are composed of measured pours, and the
application calculates cost per serve, gross margin and pour cost percentage.
Monetary values use `BigDecimal` rather than `double`, and the calculations sit
in the domain classes rather than in controllers.

Bootstrap is vendored into the image rather than loaded from a CDN, so the
application renders correctly with no internet access.

![Vendored Bootstrap and project structure](img/SpringBoot-app.png)

The image is built in two stages: a JDK stage runs the Maven build, and the
runtime stage carries only a JRE and the resulting jar. Nothing capable of
compiling code ships in the final image.

![Own application routed and its tables created](img/clean-ownApp.png)

## Task 10: Redis cache

Redis caches the public guest menu, which is read heavy and identical for every
visitor. The staff pages are deliberately not cached, because stale prices
would be worse than a slower page.

A flat DTO is cached rather than the JPA entity. Caching the entity would have
meant serializing a lazy collection and a bidirectional relationship, and would
have pushed purchase prices and cost figures into Redis, where the guest menu
has no reason to carry them.

Redis runs with `--save ""` and has no volume. A cache holds nothing that
cannot be rebuilt from PostgreSQL, so it is intentionally ephemeral.

Failures are handled by `LoggingCacheErrorHandler`, which logs instead of
rethrowing, so lookups fall through to PostgreSQL when Redis is unavailable.

## Task 11: Routing verification

The same domain and certificate serve two different kinds of response. `/`
returns `server: Caddy` with `etag` and `content-length`, which is the file
server reading from disk. `/reader/` and `/menu/` return `via: 1.1 Caddy`,
which marks a proxied response.

![File server against reverse proxy on the same domain](img/path-based-routing.png)

![Landing page, own application and reused application](img/clean-app-routing.png)

## 2.12 Challenges encountered

**Podman conflicts and a missing kernel module.** AlmaLinux ships Podman, which
provides a `docker` shim that hides the real problem when Docker CE is
installed alongside it. Separately, `iptables` on AlmaLinux 10 no longer pulls
in `kernel-modules-extra`, and `docker-ce` does not require it either, so
dockerd can fail to start because `xt_addrtype` is missing. Both were solved by
removing Podman first and installing the module explicitly.

**DuckDNS holds one TXT record per domain.** The original plan was host-based
routing with a subdomain per application. DuckDNS stores a single TXT record
that applies to all subdomains, so multiple simultaneous DNS-01 challenges
overwrite each other and validation fails. The design was changed to path-based
routing: one hostname, one certificate, one challenge, no possible collision.
This decision drove the rest of the routing configuration.

**A failed init script hidden by the restart policy.** The second database was
missing even though the log showed the init script running. The cause was
`SHIORI_DB` not being present in the `rg-postgres` environment block, so the
script executed `CREATE DATABASE ;` and failed. The container exited, the
restart policy started it again, and on that second start the data directory
was no longer empty, so PostgreSQL skipped initialisation entirely and came up
looking healthy. The fix was to add the variable, add a `${VAR:?message}` guard
so the failure is explicit, and destroy the volume to force a real first boot.
Worth recording as a general point: environment variables and
`/docker-entrypoint-initdb.d` are read only when the data directory is empty.

**HTTP 200 with a blank page.** After routing `/reader/` to Shiori, the page
returned 200 but rendered nothing. The stylesheets and scripts were arriving
with `content-type: text/html`, because Shiori did not recognise the prefixed
asset paths and answered with its index page. Path-based routing has two
independent halves that must agree: what the proxy forwards, and what the
application believes its base URL is. Shiori writes `/reader/` into its
`<base href>` but does not accept the prefix on incoming requests, so Caddy
must strip it with `handle_path`. The Spring application is the opposite case:
`context-path=/menu` means it expects the prefix, so Caddy keeps it with
`handle`. The diagnostic here is `content-type`, not the status code.

**Spring Boot 4 changed the caching libraries.** Spring Initializr rejected the
Boot version I asked for and generated 4.1.0. Boot 4.1 ships Jackson 3, so
`GenericJackson2JsonRedisSerializer`, the serializer used in nearly every
tutorial, is not on the classpath. A later version stored values correctly but
returned HTTP 500 on read: `Stream.toList()` returns a non-public immutable
list class for which Jackson cannot write a type identifier, so the write
succeeded and only the read failed. Both were resolved by configuring the
serializer with concrete types, which also produces readable JSON in Redis.

**A cache error handler that silently does nothing.** Declaring a
`CacheErrorHandler` bean has no effect on its own. The cache interceptor only
picks it up when the configuration class implements `CachingConfigurer`. Before
that change, a Redis outage produced HTTP 500 on the menu instead of falling
back to the database.

**Redis reconnection is not immediate.** After restarting Redis the application
takes 10 to 30 seconds to use the cache again. This is Lettuce connection
backoff rather than a fault, but it is worth knowing before demonstrating the
outage behaviour.

\newpage

# 3. Test results

| Test scenario | Expected result | Actual result | Evidence |
|---|---|---|---|
| HTTPS on the domain | 200, ZeroSSL certificate | 200, issuer ZeroSSL, trusted | Caddy log, browser padlock |
| Landing page at `/` | Served from disk | 200, `server: Caddy`, `etag`, `content-length: 150` | Figure: path-based routing |
| Own application at `/menu/` | 200, proxied | 200, `via: 1.1 Caddy` | Figure: own application |
| Reused application at `/reader/` | 200, proxied, styled | 200, `via: 1.1 Caddy`, UI renders | Figures: Shiori, all three routes |
| Database separation | Two databases | `rg_app` and `rg_shiori`, owner `rg_admin` | Figure: network segmentation |
| Network segmentation | No overlap except applications | `rg-data`: `rg-postgres`; `rg-edge`: `rg-caddy` | Figure: network segmentation |
| Own application persistence | Tables created by the app | `bottle`, `drink`, `drink_ingredient` | Figure: own application |
| Certificate renewal | Renewal information in the log | Renewal window logged, no manual step | Caddy log |
| Cache hit | Keys present, hits increase | Keys present after first request, hit counter increases | Command line check |
| Cache outage | Menu still returns 200 | 200 served from PostgreSQL, warning logged | Command line check |
| Clean rebuild | Builds from an unpacked archive | To be completed before submission | - |

Note on the segmentation evidence: the `docker network inspect` output was
captured while only Caddy and PostgreSQL were running. Repeating it with the
full stack up shows the two applications on both networks and is the stronger
version of the same test.

\newpage

# 4. Post implementation

## Security review

- The proxy is the only container publishing ports. PostgreSQL and Redis
  publish none and are reachable only from `rg-data`.
- Caddy has no network route to the database or the cache. A compromise of the
  internet-facing container does not reach the data tier.
- All credentials are supplied as environment variables. Nothing is written
  into a Dockerfile, a Caddyfile or an application properties file.
- SELinux was left enforcing. Bind mounts use the `:Z` suffix, which relabels
  the mounted paths and is ignored on hosts without SELinux, so the same
  compose file remains portable.
- The default Shiori account password was changed after first login.

## Known limitations

- The staff pages of the own application have no authentication. Anyone able to
  reach the domain can edit prices. Spring Security was out of scope for this
  assignment.
- A failed cache eviction can serve a stale menu until the 10 minute TTL
  expires. Eviction failures are logged rather than rethrown, so a staff edit
  always succeeds, at the cost of the guest menu lagging briefly.
- Traffic between Caddy and the applications is plain HTTP inside `rg-edge`.
  Encrypting that hop is the one remaining bonus item not implemented.
- `.env` is committed to the repository. This is required so the project starts
  with a single command and no preparation, but it is not what a real
  deployment would do. The credentials are scoped to this project and are
  rotated after grading.

## Improvements

- Add authentication to the staff pages, either in the application or as basic
  auth at the proxy.
- Terminate TLS between Caddy and the applications with an internal
  certificate.
- Reduce the runtime image further with a `jlink` stage producing a minimal
  Java runtime.
- Replace the committed `.env` with a secrets manager and a `.env.example`
  documenting the variable names.
