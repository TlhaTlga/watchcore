import {
  lazy,
  Suspense,
  useCallback,
  useEffect, //bileşen yüklendiğinde, güncellendiğinde veya silindiğinde API çağrısı, sayaç veya abonelik gibi yan etkileri yönetir. 
  useMemo, //hesaplanmış değeri hafızadan çeker
  useState, //değişebilen veriyi tutar. her veri değiştiğinde tekrar render eder
} from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useI18n } from "./i18n-context";
import { API_BASE_URL, parseApiResponse } from "./api/client";
import {
  createResultsCsv,
  downloadTextFile,
  formatValue,
  normalizeStatus,
  sanitizeFileName,
} from "./components/dashboard/dashboard-utils";
import "./App.css";
import "./components/landing/LandingPage.css";

const LandingPage = lazy(() => import("./components/landing/LandingPage"));
const DashboardPage = lazy(
  () => import("./components/dashboard/DashboardPage"),
);
//ekrana watchcore yazdıran component
function AppLoadingScreen() {
  return (
    <main className="app-loading-screen" role="status">
      <span />
      <strong>WATCHCORE</strong>
    </main>
  );
}
//uygulamanın ana kontrol merkezidir.
//Login/register, token yönetimi, backend istekleri ve dashboard verileri burada yönetilir.
function App() {
  const { t } = useI18n();
  const queryClient = useQueryClient();
  //stateler
  //başlangıçta boş string olan değerler değiştirilmek için set metodu kullanılır
  //Login/register formunda kullanıcıdan alınan bilgiler state olarka tutuluyor.
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  //sessiıon state'i
  //sayfa açıldığında browserdeki localStorage içinde token kontrolü, varsa state'e konur yoksa boş string dönülür.
  //token varsa dashboard yoksa landing ekranı gösterilir.
  const [token, setToken] = useState(
    localStorage.getItem("watchcore_token") || "",
  );
  const [refreshToken, setRefreshToken] = useState(
    localStorage.getItem("watchcore_refresh_token") || "", //tarayıcı hafızasında refresh token varsa al yoksa boş string dön
  );

  const [selectedMonitor, setSelectedMonitor] = useState(null); //başlangıç değeri boş
  const [latestResults, setLatestResults] = useState([]);
  const [manualScreenshotRequest, setManualScreenshotRequest] = useState(null);

  const [name, setName] = useState("");
  const [monitorType, setMonitorType] = useState("HTTP");
  const [url, setUrl] = useState("https://httpbin.org/status/200");
  const [host, setHost] = useState("127.0.0.1");
  const [port, setPort] = useState(8080);
  const [expectedStatusCode, setExpectedStatusCode] = useState(200);
  const [timeout, setTimeoutValue] = useState(5000);
  const [checkInterval, setCheckInterval] = useState(60);

  const [notice, setNotice] = useState({ text: "", tone: "info" });
  const [loadingState, setLoadingState] = useState({
    login: false,
    resultsId: null,
  });
  const message = notice.text;

  //görevi ekranda kullanıcıya mesaj göstermek olan fonksiyondur.
  //text gösterilecek mesaj tone ise mesajın türüdür.
  //useCallback fonksiyonun hafızada tutulmasını sağlar.
  const showNotice = useCallback((text, tone = "info") => {
    setNotice({ text, tone });
  }, []);

  //LoadingState içindeki sadece verilen alanı günceller.
  //...current eski loading değerlerini korur, [key] ise hangi alanın değişeceğin dinamik olarak belirler.
  const setLoading = useCallback((key, value) => {
    setLoadingState((current) => ({ ...current, [key]: value }));
  }, []);

  //oturumu kapatmak için kullanılır.
  //logaout veya token bozulma durumlarında kullanılır.
  const clearSession = useCallback(() => {
    queryClient.clear(); //kullanıcıya dair oluşturulan backend verilerini temizler
    localStorage.removeItem("watchcore_token");
    localStorage.removeItem("watchcore_refresh_token");
    setToken("");
    setRefreshToken("");
    setLatestResults([]);
    setSelectedMonitor(null);
  }, [queryClient]);

  //oturum açılınca kullanılır
  const storeSession = useCallback((data) => {
    //backendden gelen login cevabını alıyor.
    localStorage.setItem("watchcore_token", data.accessToken); //giriş tokeni localStorage yazar
    localStorage.setItem("watchcore_refresh_token", data.refreshToken); //refresh tokeni localStorage yazar
    setToken(data.accessToken); //react ekranının hemen güncellenmesini sağlarlar
    setRefreshToken(data.refreshToken);
  }, []);

  //login olunca setToken çalışarak aşağıdaki kontrolü yanlış durumuna çeevirir ve bu sayede landing page yerine dashboard page gösterilir.
  //acces token süresi dolmadan yeni token almayı sağlar.
  //async fonk içinde beklemeli işlermler(await, fetch) olduğu anlamına gelir.
  const refreshSession = useCallback(async () => {
    //refresh token yoksa false dön yenileme yapılamaz
    if (!refreshToken) return false;

    try {
      //token yenileme isteği atıldı
      const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken }),
      });
      //isteğe backendden gelen cevap.
      const data = await parseApiResponse(response, t("auth.sessionExpired")); //başarısızsa dönülecek cevap
      //başarılıysa tokeni kaydet.
      storeSession(data);
      return true;
    } catch {
      //başarısız olursa oturumu temizler ve kullanıcıya mesaj basar.
      clearSession();
      showNotice(t("auth.sessionExpired"), "error");
      return false;
    }
  }, [clearSession, refreshToken, showNotice, storeSession, t]); //bu değerlerden biri deişirse refreshSession oluşturulur.

  useEffect(() => {
    //token yoksa çalışmaz. token yoksa yenileme yapılamaz.
    if (!token || !refreshToken) return undefined;

    try {
      //token decode edilmeye çalışılır. hata varsa code patlamasın diye try-catch var.

      //jwt token payload kısmı okunur exp alanı token bitiş zamanını verir.
      const payload = JSON.parse(
        atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")),
      );
      //Token süresi dolmadan 1 dakika önce refreshtokeni çalıştır ancak süre geçmişse 1 saniye içinde dene.
      const refreshDelay = Math.max(
        payload.exp * 1000 - Date.now() - 60_000,
        1_000,
      );
      //token temizlenirse eski timer temilzenir aynı anda birden fazla refresh timeri kalmaz.
      const timeoutId = window.setTimeout(refreshSession, refreshDelay);
      return () => window.clearTimeout(timeoutId);
    } catch {
      return undefined;
    }
  }, [refreshSession, refreshToken, token]);

  //backende istek atarken ullanılacak olan auth headersleri hazırlar.
  //token değişirse fonksiyon yeni token ile tekrar oluşturulur.
  const getAuthHeaders = useCallback(() => {
    return {
      Authorization: `Bearer ${token}`,
      "Content-Type": "application/json",
    };
  }, [token]);

  const monitorsQuery = useQuery({
    enabled: Boolean(token),
    queryKey: ["monitors", token],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/monitors`, {
        method: "GET",
        headers: getAuthHeaders(),
      });

      //hata varsa bu mesaj basılır
      return parseApiResponse(response, t("notice.listFailed"));
    },
    refetchInterval: 15 * 1000, //her 15 saniyede bir liste tekrar çekilir
    refetchIntervalInBackground: false, //taraycı sekmesi arka plandayken çekme
    refetchOnReconnect: "always", //geri bu sekmeye dönüldüğünde çalış.
    refetchOnWindowFocus: "always",
  });
  const monitors = useMemo(
    () => monitorsQuery.data || [],
    [monitorsQuery.data],
  );

  //alarmları çekmek için kullanılır
  const alertsQuery = useQuery({
    enabled: Boolean(token),
    queryKey: ["alerts", token],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/alerts`, {
        headers: getAuthHeaders(),
      });

      return parseApiResponse(response, t("notice.alertsFailed"));
    },
    refetchInterval: 15 * 1000,
    refetchOnWindowFocus: "always",
  });
  const alerts = useMemo(() => alertsQuery.data || [], [alertsQuery.data]);

  //olayları çekmek için kullanılır
  const incidentsQuery = useQuery({
    enabled: Boolean(token),
    queryKey: ["incidents", token],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/incidents`, {
        headers: getAuthHeaders(),
      });

      return parseApiResponse(response, t("notice.incidentsFailed"));
    },
    refetchInterval: 15 * 1000,
    refetchOnWindowFocus: "always",
  });
  const incidents = useMemo(
    () => incidentsQuery.data || [],
    [incidentsQuery.data],
  );

  //bildirim loglrını çekmek için kullanılır.
  const notificationsQuery = useQuery({
    enabled: Boolean(token),
    queryKey: ["notifications", token],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/notifications/logs`, {
        headers: getAuthHeaders(),
      });

      return parseApiResponse(response, t("notice.notificationsFailed"));
    },
    refetchInterval: 10 * 1000,
    refetchOnWindowFocus: "always",
  });
  const notifications = useMemo(
    () => notificationsQuery.data || [],
    [notificationsQuery.data],
  );

  const settingsQuery = useQuery({
    enabled: Boolean(token),
    queryKey: ["user-settings", token],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/user-settings/me`, {
        headers: getAuthHeaders(),
      });

      return parseApiResponse(response, t("notice.settingsFailed"));
    },
    staleTime: 60 * 1000,
  });

  //mutation veri değiştirme işlemleri için kullanılır.
  //burada backende yeni monirör oluşturma isteği atıyor.
  const createMonitorMutation = useMutation({
    mutationFn: async (monitorPayload) => {
      const response = await fetch(`${API_BASE_URL}/monitors`, {
        method: "POST",
        headers: getAuthHeaders(),
        body: JSON.stringify(monitorPayload),
      });

      return parseApiResponse(response, t("notice.createFailed"));
    },
  });

  //monitor güncelleme isteği atılır.
  const updateMonitorMutation = useMutation({
    mutationFn: async ({ monitorId, monitorPayload }) => {
      const response = await fetch(`${API_BASE_URL}/monitors/${monitorId}`, {
        method: "PUT",
        headers: getAuthHeaders(),
        body: JSON.stringify(monitorPayload),
      });

      return parseApiResponse(response, t("notice.updateFailed"));
    },
  });

  const checkMonitorMutation = useMutation({
    mutationFn: async (monitorId) => {
      const response = await fetch(
        `${API_BASE_URL}/monitors/${monitorId}/check`,
        {
          method: "POST",
          headers: getAuthHeaders(),
        },
      );

      return parseApiResponse(response, t("notice.checkFailed"));
    },
  });

  const deleteMonitorMutation = useMutation({
    mutationFn: async (monitorId) => {
      const response = await fetch(`${API_BASE_URL}/monitors/${monitorId}`, {
        method: "DELETE",
        headers: getAuthHeaders(),
      });

      return parseApiResponse(response, t("notice.deleteFailed"));
    },
  });

  //alarmı görüldü olarak işaretlemek için kullanılır.
  const acknowledgeAlertMutation = useMutation({
    mutationFn: async (alertId) => {
      const response = await fetch(
        `${API_BASE_URL}/alerts/${alertId}/acknowledge`,
        {
          //yalnızca acknowledged kısmı değiştiğinden patch kullanıldı
          method: "PATCH",
          headers: getAuthHeaders(),
        },
      );

      return parseApiResponse(response, t("notice.acknowledgeFailed"));
    },
  });

  //Belirli bir olayı göründü olarak işaretlemek için kullanılır.
  const acknowledgeIncidentMutation = useMutation({
    mutationFn: async (incidentId) => {
      const response = await fetch(
        `${API_BASE_URL}/incidents/${incidentId}/acknowledge`,
        {
          method: "PATCH",
          headers: getAuthHeaders(),
        },
      );

      return parseApiResponse(response, t("notice.acknowledgeFailed"));
    },
  });

  //Kullanıcı ayarlarını kaydetmek için kullanılır.
  //Kullanıcı ayarları değiştiridliği için use mutation kullanıldı.
  const updateSettingsMutation = useMutation({
    //dashboardda kullanıcı tarafından oluşturulan settings verileri
    mutationFn: async (settings) => {
      const response = await fetch(`${API_BASE_URL}/user-settings/me`, {
        method: "PUT",
        headers: getAuthHeaders(),
        body: JSON.stringify(settings),
      });

      return parseApiResponse(response, t("notice.settingsSaveFailed"));
    },
  });

  //monitor sonuçlarını backendden çekmek için kullanılır.
  //manuel check işlemi sonucunda çalıştığı için use mutation kullanılır.
  const exportResultsMutation = useMutation({
    mutationFn: async ({ monitorId }) => {
      return queryClient.fetchQuery({
        queryKey: ["monitor-results", token, monitorId, "all"],
        queryFn: async () => {
          const response = await fetch(
            `${API_BASE_URL}/monitors/${monitorId}/results`,
            {
              method: "GET",
              headers: getAuthHeaders(),
            },
          );

          return parseApiResponse(response, t("notice.exportFailed"));
        },
        //15 saniye boyunca güncel kabul edilir.
        //15 saniye içerisinde istek atılırsa ön bellekten veri çekilir.
        staleTime: 15 * 1000,
      });
    },
  });

  //manuel check işleminden sonra screenshot durumu backennde takip edilir.
  const manualScreenshotQuery = useQuery({
    enabled: Boolean(token && manualScreenshotRequest), //ss request state'i dolunca manuel ss query aktif hale gelir.
    queryKey: [
      "manual-screenshot",
      token,
      //kayıt varsa bilgiyi dön yoksa undefined dön kod patlamasın.
      manualScreenshotRequest?.monitorId,
      manualScreenshotRequest?.resultId,
    ],
    queryFn: async () => {
      const { monitorId, resultId } = manualScreenshotRequest;
      const response = await fetch(
        `${API_BASE_URL}/monitors/${monitorId}/results/${resultId}/screenshot`,
        {
          method: "GET",
          headers: getAuthHeaders(),
        },
      );

      return parseApiResponse(response, t("screenshot.fetchFailed"));
    },
    refetchInterval: (query) => {
      const screenshotStatus =
        //henüz veri gelmediyse fallback olarak request status kullanılır.
        query.state.data?.status ?? manualScreenshotRequest?.status;
      return screenshotStatus === "PROCESSING" ? 1200 : false;
    },
    retry: 2, //istek hata verirse iki kere daha dene
  });

  //ekrana basılacak ss bilgisinin son hali burada hazırlanır.
  const manualScreenshot = manualScreenshotQuery.data //ss queryden veri geldiyse request ve query datayı çalıştır.
    ? {
        ...manualScreenshotRequest,
        ...manualScreenshotQuery.data, //sonra yazılan önce yazılanı ezer. data verisi şeklinde güncellenir.
      }
    : manualScreenshotQuery.isError //veri gelmediyse
      ? {
          ...manualScreenshotRequest, //eski veriyi çek
          status: "FAILED", //failed olarak güncelle
          errorMessage: t("screenshot.fetchFailed"), //mesaj gönder
        }
      : manualScreenshotRequest; //henüz bilgi gelmediyse mevcut request bilgisi kullanılır.

  const manualScreenshotImageQuery = useQuery({
    enabled: Boolean(
      token &&
      manualScreenshot?.status === "READY" &&
      manualScreenshot?.imagePath,
    ),
    queryKey: [
      "manual-screenshot-image",
      token,
      manualScreenshot?.resultId,
      manualScreenshot?.imagePath,
    ],
    queryFn: async () => {
      const response = await fetch(
        `${API_BASE_URL}${manualScreenshot.imagePath}`,
        {
          method: "GET",
          headers: getAuthHeaders(),
        },
      );

      if (!response.ok) {
        throw new Error(t("screenshot.fetchFailed"));
      }

      return response.blob(); //json formatında değil gerçek dosya dönüleceğinden blob kullanıldı.
    },
    staleTime: Number.POSITIVE_INFINITY, //her zaman güncel kabul edilsin.
  });

  //blobu ekranda görünebilen urlye çevirir.
  const manualScreenshotUrl = useMemo(
    () =>
      manualScreenshotImageQuery.data
        ? URL.createObjectURL(manualScreenshotImageQuery.data) //veri varsa geçici url oluştur
        : "", //yoksa boş stirng dön
    [manualScreenshotImageQuery.data], //blob datası değişirse urlyi yeniden hesapla
  );

  //işlem bitince geçici urlyi siler. localstorage hafızasını temizler.
  useEffect(() => {
    return () => {
      if (manualScreenshotUrl) {
        URL.revokeObjectURL(manualScreenshotUrl);
      }
    };
  }, [manualScreenshotUrl]);

  //login fonksiyonu
  async function login(event) {
    event.preventDefault(); //sayfa yenileme state boşalmasın diye engellenir.
    showNotice(""); //eski mesajlar temizlenir.
    setLoading("login", true);

    try {
      //landingpage içinde form submit olunca çalışır.
      const response = await fetch(`${API_BASE_URL}/auth/login`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          email,
          password,
        }),
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.message || t("auth.failed"));
      }

      //tokenları kaydeder.
      storeSession(data);
      showNotice(t("auth.success"), "success");
    } catch (error) {
      showNotice(error.message, "error");
    } finally {
      setLoading("login", false);
    }
  }

  //kaydolma işlemini yapan fonksiyon.
  async function register(event) {
    event.preventDefault();
    showNotice(""); //eski mesajlar silinir

    if (password !== confirmPassword) {
      showNotice(t("auth.passwordMismatch"), "error");
      return false;
    }

    setLoading("register", true);

    //register api isteği
    try {
      const response = await fetch(`${API_BASE_URL}/auth/register`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          firstName,
          lastName,
          email,
          password,
        }),
      });

      //cevap başarısızsa hata fırlatır
      await parseApiResponse(response, t("auth.registerFailed"));
      //form alanlarını temizler
      setFirstName("");
      setLastName("");
      setPassword("");
      setConfirmPassword("");
      showNotice(t("auth.registerSuccess"), "success");
      return true;
    } catch (error) {
      showNotice(error.message, "error");
      return false;
    } finally {
      setLoading("register", false); //kayıt işlemi yalnızca bir kez yapılabileceğinden ötürü register load kapatılır.
    }
  }

  //şifre sıfırlama e-postası istenir.
  async function forgotPassword(recoveryEmail) {
    const response = await fetch(`${API_BASE_URL}/auth/forgot-password`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: recoveryEmail }),
    });
    const data = await parseApiResponse(response, t("auth.recoveryFailed"));
    return data.message;
  }

  async function resetPassword(resetToken, newPassword) {
    const response = await fetch(`${API_BASE_URL}/auth/reset-password`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ token: resetToken, password: newPassword }),
    });
    const data = await parseApiResponse(response, t("auth.resetFailed"));
    return data.message;
  }

  //mail doğrulama tokeni backende gönderilierek hesap doğrulanır.

  //mail doğrulama linkinden gelen token alınarak verifyEmail fonksiyonuna verilir.
  const verifyEmail = useCallback(
    async (verificationToken) => {
      const response = await fetch(`${API_BASE_URL}/auth/verify-email`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token: verificationToken }),
      });
      const data = await parseApiResponse(response, t("auth.verifyFailed"));
      return data.message;
    },
    [t],
  ); //dil değişirse verificationToken değişsin.

  //manuel yenileme fonksiyonu.
  async function refreshMonitors() {
    showNotice("");
    const result = await monitorsQuery.refetch();

    if (result.error) {
      showNotice(result.error.message, "error");
      return;
    }

    showNotice(t("notice.listUpdated"), "success");
  }

  //monitör oluşturma fonksiyonu
  async function createMonitor(event) {
    event.preventDefault();
    showNotice("");
    try {
      const isHttpMonitor = monitorType === "HTTP";
      const isServerMonitor = monitorType === "SERVER";

      await createMonitorMutation.mutateAsync({
        //backende gidecek olan payload
        name,
        description: t(
          isHttpMonitor
            ? "add.defaultDescription.http"
            : isServerMonitor
              ? "add.defaultDescription.server"
              : "add.defaultDescription.ping",
        ),
        monitorType,
        url: isHttpMonitor ? url : null,
        host: isHttpMonitor ? null : host,
        port: isServerMonitor ? Number(port) : null,
        requestMethod: isHttpMonitor ? "GET" : null,
        expectedStatusCode: isHttpMonitor ? Number(expectedStatusCode) : null,
        timeout: Number(timeout),
        checkInterval: Number(checkInterval),
      });

      showNotice(t("notice.created"), "success");
      setName("");
      await queryClient.invalidateQueries({ queryKey: ["monitors", token] }); //listenin eski olması ihtimaline karşın tekrar çeker.
    } catch (error) {
      showNotice(error.message, "error");
    }
  }

  //monitor güncelleme fonksiyonu.
  async function updateMonitor(monitorId, monitorPayload) {
    showNotice("");

    try {
      await updateMonitorMutation.mutateAsync({ monitorId, monitorPayload });
      await queryClient.invalidateQueries({ queryKey: ["monitors", token] });
      showNotice(t("notice.updated"), "success");
      return true;
    } catch (error) {
      showNotice(error.message, "error");
      return false;
    }
  }

  async function checkMonitor(monitorId) {
    showNotice("");
    setManualScreenshotRequest(null);
    try {
      const data = await checkMonitorMutation.mutateAsync(monitorId);

      //backend cevapta ss duruu ve result id döndüyse süreç takip edilir.
      if (data.screenshotStatus && data.resultId) {
        setManualScreenshotRequest({
          //polling query durumunu tetiklemek için state doldurulur.
          monitorId,
          resultId: data.resultId,
          status: data.screenshotStatus,
        });
      }

      showNotice(
        t("notice.checkComplete", {
          code: formatValue(data.statusCode),
          status: t(`status.${normalizeStatus(data.status)}`),
        }),
        normalizeStatus(data.status) === "DOWN" ? "error" : "success",
      );
      //kontrol sonrası monitor durumu değişmiş olabilir. Bu sebeple liste tekrar çekilir.
      await queryClient.invalidateQueries({ queryKey: ["monitors", token] });
      await queryClient.invalidateQueries({
        //monitore ati result list değiştiyse mevcut cache geçersiz kılınır.
        queryKey: ["monitor-results", token, monitorId],
      });
      await Promise.all([
        //tüm işlemleri aynı anda başlatır.
        //kontrol sonucunda alarm durumu ortaya çıkmış olabilir.
        queryClient.invalidateQueries({ queryKey: ["alerts", token] }),
        queryClient.invalidateQueries({ queryKey: ["incidents", token] }),
        queryClient.invalidateQueries({ queryKey: ["notifications", token] }),
      ]);
      await fetchLatestResults(monitorId);
    } catch (error) {
      showNotice(error.message, "error");
    }
  }

  //seçili mointorun son sonuçları getirmeye yarayan fonksiyon.
  async function fetchLatestResults(monitorId) {
    showNotice("");
    setLoading("resultsId", monitorId);

    try {
      const data = await queryClient.fetchQuery({
        queryKey: ["monitor-results", token, monitorId, "latest"],
        queryFn: async () => {
          const response = await fetch(
            `${API_BASE_URL}/monitors/${monitorId}/results/latest`,
            {
              method: "GET",
              headers: getAuthHeaders(),
            },
          );

          return parseApiResponse(response, t("notice.resultsFailed"));
        },
        staleTime: 5 * 1000,
      });

      setSelectedMonitor(monitorId);
      setLatestResults(data);
      showNotice(t("notice.latestLoaded"), "success");
    } catch (error) {
      showNotice(error.message, "error");
    } finally {
      setLoading("resultsId", null);
    }
  }

  //monitor silmeye yarayan fonksiyon
  async function deleteMonitor(monitorId) {
    showNotice("");
    try {
      await deleteMonitorMutation.mutateAsync(monitorId);

      showNotice(t("notice.deleted"), "success");
      setLatestResults([]);
      setSelectedMonitor(null);
      queryClient.removeQueries({
        queryKey: ["monitor-results", token, monitorId],
      });
      await queryClient.invalidateQueries({ queryKey: ["monitors", token] });
      return true;
    } catch (error) {
      showNotice(error.message, "error");
      return false;
    }
  }

  //monitor sonuçlarını csv veya json olarak indirmeye yarayan fonksiyon
  async function exportMonitorResults(monitor, format) {
    showNotice("");

    try {
      const results = await exportResultsMutation.mutateAsync({
        format,
        monitorId: monitor.id,
      });

      if (!Array.isArray(results) || results.length === 0) {
        showNotice(t("notice.noExport"), "info");
        return;
      }

      const safeMonitorName = sanitizeFileName(monitor.name || "monitor");
      const dateStamp = new Date().toISOString().slice(0, 10);
      const fileName = `${safeMonitorName}-results-${dateStamp}.${format}`;
      const file =
        format === "csv"
          ? {
              content: createResultsCsv(results),
              mimeType: "text/csv;charset=utf-8",
            }
          : {
              content: JSON.stringify(results, null, 2),
              mimeType: "application/json;charset=utf-8",
            };

      downloadTextFile(file.content, fileName, file.mimeType);
      showNotice(
        t("notice.exported", {
          count: results.length,
          format: format.toUpperCase(),
        }),
        "success",
      );
    } catch (error) {
      showNotice(error.message, "error");
    }
  }

  //alarm durumunu ack olarak işaretleyen fonksiyon.
  async function acknowledgeAlert(alertId) {
    showNotice("");
    try {
      await acknowledgeAlertMutation.mutateAsync(alertId);
      await queryClient.invalidateQueries({ queryKey: ["alerts", token] }); //alarm verisinin eskimesine karşın yeniden çeker.
      showNotice(t("notice.alertAcknowledged"), "success");
    } catch (error) {
      showNotice(error.message, "error");
    }
  }

  //olayları ack olarak işaretleyen metod
  async function acknowledgeIncident(incidentId) {
    showNotice("");
    try {
      await acknowledgeIncidentMutation.mutateAsync(incidentId);
      await queryClient.invalidateQueries({ queryKey: ["incidents", token] });
      showNotice(t("notice.incidentAcknowledged"), "success");
    } catch (error) {
      showNotice(error.message, "error");
    }
  }

  //kullanıcı ayarlarını kaydetmeye yarayan fonksiyon
  async function saveSettings(settings) {
    showNotice("");
    try {
      const updatedSettings =
        await updateSettingsMutation.mutateAsync(settings);
      queryClient.setQueryData(["user-settings", token], updatedSettings);
      showNotice(t("notice.settingsSaved"), "success");
      return true;
    } catch (error) {
      showNotice(error.message, "error");
      return false;
    }
  }

  //çıkış yapma işlemini yapan fonksiyon
  async function logout() {
    if (refreshToken) {
      fetch(`${API_BASE_URL}/auth/logout`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken }),
      }).catch(() => undefined); //logout isteği hata verse bile hata yutulur çünkü zaten oturum temizlenecek.
    }
    clearSession();
    showNotice(t("notice.loggedOut"), "info");
  }

  //ekrandaki mesajları 4.5 saniye sonra otomatik olarak kapatmaya yarar
  useEffect(() => {
    //mesaj yoksa undefined dön
    if (!notice.text) {
      return undefined;
    }

    //mesajın ekranda 4.5 saniye kalmasını sağlar. current ile her yeni mesaj geldiğinde timerı sıfırlar.
    const timeoutId = window.setTimeout(() => {
      setNotice((current) =>
        current.text === notice.text ? { text: "", tone: "info" } : current,
      );
    }, 4500);

    //eski mesajın timerini siler
    return () => window.clearTimeout(timeoutId);
  }, [notice.text]);

  //monitor durumları
  const monitorStats = useMemo(() => {
    return {
      total: monitors.length,
      up: monitors.filter((monitor) => normalizeStatus(monitor.status) === "UP")
        .length, //up monitor sayısı
      down: monitors.filter(
        (monitor) => normalizeStatus(monitor.status) === "DOWN",
      ).length, //down monitor sayısı
      degraded: monitors.filter(
        (monitor) => normalizeStatus(monitor.status) === "DEGRADED",
      ).length, //degraged monitor sayısı
      unknown: monitors.filter(
        (monitor) => normalizeStatus(monitor.status) === "UNKNOWN",
      ).length, //unknown monitor sayısı
    };
  }, [monitors]);

  //dashboardda gösterilecek tüm loading durumlarını tek bir obje içinde toplamak.
  const effectiveLoadingState = {
    ...loadingState,
    checkingId: checkMonitorMutation.isPending
      ? checkMonitorMutation.variables
      : null,
    create: createMonitorMutation.isPending,
    updatingId: updateMonitorMutation.isPending
      ? updateMonitorMutation.variables?.monitorId
      : null,
    deletingId: deleteMonitorMutation.isPending
      ? deleteMonitorMutation.variables
      : null,
    exportFormat: exportResultsMutation.isPending
      ? exportResultsMutation.variables?.format
      : null,
    exportingId: exportResultsMutation.isPending
      ? exportResultsMutation.variables?.monitorId
      : null,
    monitors: monitorsQuery.isPending,
    monitorsFetching: monitorsQuery.isFetching,
    acknowledgingAlertId: acknowledgeAlertMutation.isPending
      ? acknowledgeAlertMutation.variables
      : null,
    acknowledgingIncidentId: acknowledgeIncidentMutation.isPending
      ? acknowledgeIncidentMutation.variables
      : null,
    savingSettings: updateSettingsMutation.isPending,
  };

  if (!token) {
    return (
      <Suspense fallback={<AppLoadingScreen />}>
        <LandingPage
          confirmPassword={confirmPassword}
          email={email}
          firstName={firstName}
          lastName={lastName}
          password={password}
          register={register}
          setEmail={setEmail}
          setConfirmPassword={setConfirmPassword}
          setFirstName={setFirstName}
          setLastName={setLastName}
          setPassword={setPassword}
          login={login}
          loginLoading={loadingState.login}
          registerLoading={loadingState.register}
          message={message}
          forgotPassword={forgotPassword}
          resetPassword={resetPassword}
          verifyEmail={verifyEmail}
        />
      </Suspense>
    );
  }

  return (
    <Suspense fallback={<AppLoadingScreen />}>
      <DashboardPage
        monitors={monitors}
        alerts={alerts}
        incidents={incidents}
        notifications={notifications}
        settings={settingsQuery.data}
        monitorStats={monitorStats}
        latestResults={latestResults}
        manualScreenshot={
          manualScreenshot
            ? {
                ...manualScreenshot,
                status: manualScreenshotImageQuery.isError
                  ? "FAILED"
                  : manualScreenshot.status,
                errorMessage: manualScreenshotImageQuery.isError
                  ? t("screenshot.fetchFailed")
                  : manualScreenshot.errorMessage,
                imageUrl: manualScreenshotUrl,
              }
            : null
        }
        selectedMonitor={selectedMonitor}
        message={message}
        messageTone={notice.tone}
        loadingState={effectiveLoadingState}
        queryState={{
          dataUpdatedAt: monitorsQuery.dataUpdatedAt,
          isError:
            monitorsQuery.isError ||
            alertsQuery.isError ||
            incidentsQuery.isError ||
            notificationsQuery.isError,
          isFetching:
            monitorsQuery.isFetching ||
            alertsQuery.isFetching ||
            incidentsQuery.isFetching ||
            notificationsQuery.isFetching,
          alertsLoading: alertsQuery.isPending,
          incidentsLoading: incidentsQuery.isPending,
          notificationsLoading: notificationsQuery.isPending,
          settingsLoading: settingsQuery.isPending,
        }}
        token={token}
        getAuthHeaders={getAuthHeaders}
        name={name}
        url={url}
        expectedStatusCode={expectedStatusCode}
        host={host}
        timeout={timeout}
        checkInterval={checkInterval}
        monitorType={monitorType}
        port={port}
        setName={setName}
        setHost={setHost}
        setMonitorType={setMonitorType}
        setPort={setPort}
        setUrl={setUrl}
        setExpectedStatusCode={setExpectedStatusCode}
        setTimeoutValue={setTimeoutValue}
        setCheckInterval={setCheckInterval}
        refreshMonitors={refreshMonitors}
        createMonitor={createMonitor}
        updateMonitor={updateMonitor}
        checkMonitor={checkMonitor}
        fetchLatestResults={fetchLatestResults}
        exportMonitorResults={exportMonitorResults}
        deleteMonitor={deleteMonitor}
        acknowledgeAlert={acknowledgeAlert}
        acknowledgeIncident={acknowledgeIncident}
        saveSettings={saveSettings}
        logout={logout}
      />
    </Suspense>
  );
}

export default App;
