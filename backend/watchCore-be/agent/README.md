# WatchCore Server Agent

Bu agent Linux veya macOS sunucunun CPU, RAM, disk, ağ, uptime, load
average ve process metriklerini WatchCore backend'e gönderir. Harici
Python paketi gerektirmez.

## Kurulum

1. WatchCore içinde bir `SERVER` monitor oluştur.
2. `POST /api/v1/monitors/{monitorId}/agent-token` isteğiyle agent tokenı üret.
3. Tokenı yalnızca sunucudaki güvenli environment/config alanında sakla.
4. Agentı aşağıdaki değişkenlerle çalıştır:

```bash
export WATCHCORE_AGENT_URL="https://watchcore.example.com"
export WATCHCORE_AGENT_TOKEN="wc_agent_..."
export WATCHCORE_AGENT_INTERVAL="60"
python3 watchcore_agent.py
```

`WATCHCORE_AGENT_INTERVAL` en az 30 saniyedir. Farklı bir diski izlemek
için `WATCHCORE_AGENT_DISK_PATH` kullanılabilir.

Token yeniden üretildiğinde eski token anında geçersiz olur. Tokenı
loglara, Git deposuna veya frontend koduna ekleme.
