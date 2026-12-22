# WatchCore Backend

## Ortam yapılandırması

Geliştirme ortamında `application.yaml` içindeki yerel varsayılanlar
kullanılabilir. Production ortamında `prod` profilini ve zorunlu ortam
değişkenlerini kullanın:

```bash
export SPRING_PROFILES_ACTIVE=prod
export DB_URL="jdbc:postgresql://localhost:5432/watchcore"
export DB_USERNAME="watchcore"
export DB_PASSWORD="strong-password"
export JWT_SECRET="at-least-32-random-characters"
export WATCHCORE_ALLOWED_ORIGINS="https://app.example.com"
```

Tam değişken listesi `.env.example` dosyasındadır. Spring Boot `.env`
dosyasını kendiliğinden yüklemez; değişkenleri shell, IDE run configuration,
Docker Compose veya deployment platformu üzerinden uygulamaya aktarın.

`WATCHCORE_ALLOWED_ORIGINS` virgülle ayrılmış bir veya daha fazla kesin origin
kabul eder. Credential kullanılan CORS yapılandırmasında wildcard origin
kullanmayın.

## Manual check screenshots

Manual HTTP checks create a browser screenshot only when the resulting monitor
status is `UP` or `DEGRADED`. Scheduled checks never create screenshots.

Install the matching Chromium binary once after cloning or updating the
Playwright dependency:

```bash
./gradlew playwrightInstall --max-workers=4
```

Screenshots are stored in `./data/screenshots` by default and their metadata is
stored in PostgreSQL. Override the file location with
`WATCHCORE_SCREENSHOT_PATH`.

Flyway automatically baselines the existing database and creates the
`monitor_screenshots` table before Hibernate validation runs.

Screenshot files older than 30 days are removed by the scheduled cleanup job.
