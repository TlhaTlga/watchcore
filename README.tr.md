# WatchCore

[English](README.md) · **Türkçe**

## Quality checks

Frontend kalite kapısı lint, Node tabanlı regresyon testleri ve production
build adımlarını birlikte çalıştırır. Build sonrasında her JavaScript chunk'ının
500 KB sınırının altında kaldığı da doğrulanır:

```bash
cd frontend/watchcore-fe
npm ci
npm run check
```

Backend test paketi Java 21 ve çalışan bir PostgreSQL veritabanı gerektirir:

```bash
cd backend/watchCore-be
./gradlew test
```

`.github/workflows/ci.yml` her pull request ve `main` push işleminde bu iki
kontrolü temiz bir PostgreSQL veritabanıyla otomatik olarak çalıştırır.

## Production deployment

WatchCore production paketi üç servisten oluşur:

- `frontend`: React buildini sunan ve `/api` isteklerini backend'e aktaran Nginx.
- `backend`: Spring Boot API, scheduler, agent ve Playwright screenshot işlemleri.
- `postgres`: uygulama verisi ve Flyway migration geçmişi.

Önce örnek environment dosyasını kopyalayın ve güvenli değerler girin:

```bash
cp .env.docker.example .env
```

En az `DB_PASSWORD` ve 32 karakterden uzun rastgele bir `JWT_SECRET`
tanımlanmalıdır. Ardından sistemi başlatın:

```bash
docker compose up --build -d
docker compose ps
```

Varsayılan uygulama adresi `http://localhost:8080` olur. Loglar ve servis
durumları aşağıdaki komutlarla izlenebilir:

```bash
docker compose logs -f backend
docker compose logs -f frontend
docker compose exec postgres pg_isready -U watchcore -d watchcore
```

Uygulamayı durdurmak veritabanı ve screenshot volume'larını silmez:

```bash
docker compose down
```

`docker compose down -v` kalıcı verileri de sildiği için yalnızca bilinçli bir
temiz kurulum gerektiğinde kullanılmalıdır.

## Nasıl geliştirildi?

Yapay zekâ desteğiyle geliştirildi. Yapay zekâyla yazılan commit'lerde `Co-Authored-By` satırı bulunur.
