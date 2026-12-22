# WatchCore Scroll-Driven Landing Mimarisi

## 1. Temel fikir

Sahne dört bağımsız katmandan oluşur:

1. **Raster arka plan:** Orman görseli normal bir CSS background katmanıdır.
2. **WebGL katmanı:** Dünya, atmosfer ve bulutlar React Three Fiber ile çizilir.
3. **HTML arayüz katmanı:** Başlık, login formu, servis kartları ve navigasyon normal DOM elemanlarıdır.
4. **Scroll kontrol katmanı:** Framer Motion, kullanıcının sahne içindeki konumunu `0` ile `1` arasında bir değere çevirir.

Bu ayrım sayesinde WebGL yalnızca görsel işi yapar. Formlar, butonlar ve metinler canvas içine çizilmez; erişilebilir ve tıklanabilir HTML olarak kalır.

## 2. Sticky sahne nasıl çalışıyor?

`scroll-story` elemanının yüksekliği `620svh`, içindeki `scroll-stage` elemanının yüksekliği ise `100svh` olarak tanımlıdır.

```css
.scroll-story {
  height: 620svh;
}

.scroll-stage {
  position: sticky;
  top: 0;
  height: 100svh;
}
```

Tarayıcı dış kapsayıcı boyunca scroll ederken `scroll-stage` ekranda sabit kalır. Kullanılabilir animasyon mesafesi yaklaşık olarak şu şekilde hesaplanır:

```text
animasyon mesafesi = story yüksekliği - viewport yüksekliği
animasyon mesafesi = 620svh - 100svh = 520svh
```

Yüksekliği artırmak animasyonu yavaşlatır ve kullanıcıya daha uzun bir sahne verir. Yüksekliği azaltmak sahneyi hızlandırır.

## 3. Scroll değeri nasıl üretiliyor?

Framer Motion'daki `useScroll`, yalnızca ilgili story bölümünü takip eder:

```jsx
const { scrollYProgress } = useScroll({
  target: storyRef,
  offset: ["start start", "end end"],
});
```

Sonuç bir `MotionValue` değeridir:

```text
Sahnenin başlangıcı = 0
Sahnenin ortası      = 0.5
Sahnenin sonu        = 1
```

Ham scroll hareketindeki küçük sıçramalar `useSpring` ile yumuşatılır:

```jsx
const smoothProgress = useSpring(scrollYProgress, {
  stiffness: 82,
  damping: 24,
  mass: 0.22,
});
```

Buradaki önemli mimari karar, bütün animasyonların aynı `smoothProgress` değerini kullanmasıdır. Böylece dünya, form ve servis kartları birbirinden kopmaz.

## 4. Bir progress değeri animasyona nasıl dönüşüyor?

DOM elemanları için `useTransform` kullanılır. Ana Dünya/login sekansı toplam progress'in ilk yüzde 62'sine sıkıştırılır ve `heroProgress` adında ikinci bir `0 → 1` değeri üretir. Örneğin login formu bu alt zaman çizelgesinin yüzde 38 ile yüzde 62 aralığında belirir:

```jsx
const loginOpacity = useTransform(
  heroProgress,
  [0, 0.38, 0.62],
  [0, 0, 1],
);
```

Bu eşleştirmenin anlamı:

| Scroll progress | Login opacity |
|---|---:|
| `0` | `0` |
| `0.38` | `0` |
| `0.62` | `1` |
| `1` | `1` |

Aynı yöntem `translate`, `scale` ve diğer görsel değerler için kullanılabilir.

## 5. Sahnenin zaman çizelgesi

| Progress | Sahne davranışı |
|---|---|
| `0.00–0.12` | Büyük Dünya ve scroll yönlendirmesi görünür. |
| `0.12–0.42` | Yörüngeler, servis durumları ve login formu belirir. |
| `0.47–0.62` | Dünya, servis ağı ve hero arayüzü sağdan sahneyi terk eder. |
| `0.62–0.70` | Workflow başlığı aynı orman üzerinde görünür. |
| `0.68–0.90` | Üç özellik kartı sırayla sahneye gelir. |
| `0.91–1.00` | Kartlar çıkar ve Monitor–Measure–Notify akışı görünür. |

## 6. Dünya nasıl hareket ediyor?

React Three Fiber'ın `useFrame` fonksiyonu her render karesinde çalışır. O karede güncel scroll değeri okunur:

```jsx
const progress = scrollProgress.get();
```

Progress daha doğal hızlanıp yavaşlasın diye smoothstep formülü uygulanır:

```text
eased = progress × progress × (3 - 2 × progress)
```

Ardından başlangıç ve bitiş değerleri arasında interpolation yapılır:

```jsx
const targetScale = THREE.MathUtils.lerp(1.58, 1.02, easedProgress);
```

`lerp`, iki değer arasında doğrusal bir hedef üretir. `damp` ise dünyanın doğrudan hedefe sıçramasını engeller:

```jsx
group.position.x = THREE.MathUtils.damp(
  group.position.x,
  targetX,
  4.2,
  delta,
);
```

Özet olarak:

```text
scroll → progress → hedef konum/ölçek → damp → ekrandaki yumuşak hareket
```

## 7. Texture katmanları

| Texture | Görevi |
|---|---|
| `day.webp` | Güneş gören yüzeyin rengi |
| `night.webp` | Karanlık taraftaki şehir ışıkları |
| `clouds.webp` | Ayrı ve daha yavaş dönen bulut küresi |
| `normal.webp` | Dağ ve yüzey detaylarının ışığa tepkisi |
| `specular.webp` | Okyanusların karalara göre daha parlak görünmesi |

Dünya, bulut ve atmosfer için üç ayrı sphere kullanılır:

```text
Earth surface sphere  → radius 1.000
Cloud sphere          → radius 1.012
Atmosphere sphere     → radius 1.075
```

Birbirine çok yakın ama farklı yarıçaplar, katmanların yüzeyde titremesini önler.

## 8. Gündüz ve gece shader mantığı

Shader her piksel için yüzey normali ile güneş yönünün dot product değerini hesaplar:

```glsl
float sunAmount = dot(surfaceNormal, sunDirection);
```

Sonucun anlamı:

```text
Pozitif değer  → yüzey güneşe bakıyor
Sıfıra yakın   → gün/gece sınırı
Negatif değer  → yüzey güneşten uzak, gece tarafı
```

`smoothstep` gün/gece sınırının keskin bir çizgi yerine yumuşak bir terminatör olmasını sağlar. Son renk, gündüz ve gece texture'larının bu değere göre karıştırılmasıyla oluşur.

## 9. Mouse parallax mantığı

Pointer koordinatları viewport içinde `-1` ile `1` aralığına normalize edilir:

```text
sol kenar = -1
merkez    = 0
sağ kenar = 1
```

Bu değer dünyanın rotasyonuna çok küçük bir miktarda eklenir. Mouse hareketi ana animasyon değildir; yalnızca sahneye derinlik veren ikincil bir etkidir.

## 10. Katman sırası

```text
z-index 12  Navigasyon
z-index  7  Login formu
z-index  6  Başlık ve açıklama
z-index  5  Yörüngeler ve servis kartları
z-index  2  WebGL dünya
z-index  1  Renk/vignette katmanı
z-index  0  Orman arka planı
```

Bu sıra özellikle login formunun canvas üzerinde tıklanabilir kalmasını sağlar.

## 11. Performans kararları

- 8K kaynaklar doğrudan tarayıcıya gönderilmedi.
- Tüm production haritaları `2048 × 1024` boyutunda kullanılıyor.
- 2K sınırı, GPU texture belleğini kontrollü tutarken hero için yeterli detay sağlıyor.
- Canvas pixel ratio değeri en fazla `1.5` ile sınırlandı.
- DOM animasyonları `transform` ve `opacity` üzerinden yapılıyor.
- Canvas ile HTML aynı scroll kaynağını paylaşsa da ayrı render sistemleri olarak çalışıyor.
- `prefers-reduced-motion` açık olduğunda sahne çıkıştan önceki sabit login kompozisyonunu gösteriyor.
- `760 px` altındaki ekranlarda dünya daha küçük bir final ölçeğine gider ve servis ağı gizlenir.

## 12. WebGL fallback

WebGL desteklenmeyen veya context'i kaybolan bir tarayıcıda sahnenin sağ tarafı boş bırakılmaz. `fallback.webp`, WebGL canvas ile aynı scroll progress değerini kullanarak ölçeklenir ve sağa hareket eder.

```text
WebGL hazır           → statik fallback opacity 0
WebGL yükleniyor      → statik fallback opacity 1
WebGL context kayıp   → statik fallback opacity 1
WebGL geri geldi      → statik fallback opacity 0
```

Bu yaklaşım progressive enhancement olarak adlandırılır: temel görsel deneyim her cihazda çalışır, destekleyen cihazlarda gerçek 3B deneyim devreye girer.

## 13. Dosya sorumlulukları

| Dosya | Sorumluluk |
|---|---|
| `src/components/landing/LandingPage.jsx` | Scroll progress, HTML katmanları ve login formu |
| `src/components/landing/EarthScene.jsx` | Three.js sahnesi, shader ve dünya hareketi |
| `src/components/landing/LandingPage.css` | Sticky düzen, katman sırası ve responsive tasarım |
| `src/assets/earth/*` | Optimize edilmiş dünya texture'ları |
| `src/assets/hero-forest.webp` | Temiz orman arka planı |

## 14. Daha sonra en sık değiştirilecek değerler

- Sahne süresi: `.scroll-story` içindeki `height`
- Login'in geliş zamanı: `loginOpacity` ve `loginY` input aralıkları
- Dünya başlangıç/sahne boyutu: `startScale` ve `stagedScale`
- Dünyanın sahne/çıkış konumu: `stagedX` ve `exitX`
- Dünya üzerindeki görünen kıta: `targetRotationY` başlangıç değeri
- Servis kartlarının yerleri: `.status-api`, `.status-database`, `.status-server`, `.status-web`
- Işığın geliş yönü: shader içindeki `uSunDirection`

## 15. Login ve backend ilişkisi

Animasyon login mantığını değiştirmez. Form submit olduğunda mevcut `login` fonksiyonu çalışır ve `/api/v1/auth/login` endpoint'ine istek atar. Görsel katman ile authentication katmanı bu nedenle birbirinden bağımsızdır.

## 16. Tek viewport içinde kesintisiz sahne

Sayfa içeriği artık birbirini takip eden normal bölümler halinde aşağı kaymaz. `620svh` yüksekliğindeki dış container scroll mesafesini üretirken tek `100svh` sahne bütün deneyim boyunca sticky kalır.

```text
Fiziksel scroll devam eder
→ viewport hareket etmez
→ orman aynı piksel konumunda kalır
→ yalnızca aktif sahne katmanları değişir
```

Toplam `sceneProgress`, ilk faz için yeniden ölçeklenir:

```jsx
const heroProgress = useTransform(sceneProgress, [0, 0.62], [0, 1]);
```

Bu sayede mevcut Dünya animasyonunun kendi `0 → 1` mantığı bozulmaz; yalnızca toplam hikâyenin ilk yüzde 62'sinde tamamlanır. Sonraki workflow ve architecture panelleri doğrudan toplam `sceneProgress` değerini kullanır.

Orman katmanında scroll'a bağlı `scale`, `translate` veya opacity bulunmaz. Sahne boyunca aynı DOM elemanı görünür kalır:

```text
0.00–0.62  hero + dünya
0.62–0.95  workflow + özellik kartları
0.91–1.00  mimari akış
arka plan   her fazda aynı forest-backdrop
```

Navigasyondaki anchor bağlantıları sticky panelin kendisine değil, uzun story container içindeki görünmez zaman işaretlerine gider. Böylece “Features” bağlantısı workflow progress'ine, “How it works” bağlantısı final mimari progress'ine scroll eder.
