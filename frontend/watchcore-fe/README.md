# WatchCore Frontend

React ve Vite tabanlı WatchCore kullanıcı arayüzüdür.

## Yerel çalıştırma

Örnek ortam dosyasını kopyalayın:

```bash
cp .env.example .env.local
```

Bağımlılıkları kurup geliştirme sunucusunu başlatın:

```bash
npm install
npm run dev
```

`VITE_API_BASE_URL`, backend API kök adresini belirtir. Yerel varsayılan:

```text
http://localhost:8080/api/v1
```

Production build:

```bash
npm run build
```

`.env` ve `.env.local` dosyaları Git'e eklenmez. Yalnızca
`.env.example` sürüm kontrolünde tutulur.
