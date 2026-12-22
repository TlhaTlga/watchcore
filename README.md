# watchcore

**English** · [Türkçe](README.tr.md)

[![tests](https://github.com/TlhaTlga/watchcore/actions/workflows/ci.yml/badge.svg)](https://github.com/TlhaTlga/watchcore/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java%2021-E76F00)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot%203-6DB33F)
![React 19](https://img.shields.io/badge/React%2019-149ECA)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL%2017-4169E1)
[![License](https://img.shields.io/badge/license-MIT-lightgrey)](LICENSE)

Monitors websites, hosts and servers, notices when something behaves unusually, and groups the problems into incidents.

![Dashboard with four working monitors and one that is down](docs/dashboard.jpg)

## Features

- **Three monitor types:** HTTP (with TLS certificate details), ping and server (TCP port)
- **Server agent:** a small Python script without dependencies that reports CPU, memory, disk and network from Linux or macOS
- **Anomaly detection:** compares each check with the monitor's own history
- **Alerts and incidents:** with acknowledgement and a queue for e-mail notifications
- **Screenshots:** a manual check of a working website also takes a picture of the page
- **AI explanations (optional):** describes an anomaly in plain language
- **Accounts:** sign-up, e-mail verification and password reset
- **Languages:** Turkish, English, French and German

![Landing page with a 3D Earth](docs/landing.jpg)

## Run it

With Docker:

```bash
git clone https://github.com/TlhaTlga/watchcore.git && cd watchcore
cp .env.docker.example .env    # then set DB_PASSWORD and JWT_SECRET in .env
docker compose up --build
```

Open <http://localhost:8080>. E-mail and AI explanations are off by default.

For development, with Java 21, Node.js 22 and a PostgreSQL database named `watchCore`:

```bash
cd backend/watchCore-be && ./gradlew bootRun
cd frontend/watchcore-fe && npm ci && npm run dev    # in a second terminal
```

Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` if your database is different. All settings are in [`.env.example`](backend/watchCore-be/.env.example).

## How it works

```mermaid
flowchart LR
    UI[React dashboard] --> API[Spring Boot API]
    S[Scheduler] --> C[HTTP, ping and server checks]
    API -->|manual check| C
    A[Python agent] -->|server metrics| API
    C --> F[Compare with history]
    F --> I[Alerts and incidents]
    I --> N[E-mail queue]
    API --> DB[(PostgreSQL)]
    F --> DB
    I --> DB
```

- **Anomaly score:** each metric is compared with its median and median absolute deviation, so a few old outliers do not distort the baseline. It needs at least 10 earlier checks and flags scores of 3.5 or more.
- **Rules decide, AI explains:** the health state and score come from fixed rules. The language model only explains them and cannot change them.
- **Tokens:** refresh, verification and reset tokens are stored only as SHA-256 hashes. A refresh token works once.
- **Database changes:** the schema is versioned with Flyway.

## Tests

```bash
cd backend/watchCore-be && ./gradlew test      # 84 tests, needs PostgreSQL
cd frontend/watchcore-fe && npm run check      # lint, tests, build and bundle size
```

## Limits

- The scheduler runs once a minute and checks monitors one after another, so many slow sites would delay each other.
- API messages and code comments are in Turkish.

## How it was built

Developed with AI assistance. Commits written with AI are marked with a `Co-Authored-By` line.

## Credits and license

The code is licensed under MIT. Earth textures are by [Solar System Scope](https://www.solarsystemscope.com/textures/) (CC BY 4.0), see [ATTRIBUTION.md](frontend/watchcore-fe/src/assets/earth/ATTRIBUTION.md).
