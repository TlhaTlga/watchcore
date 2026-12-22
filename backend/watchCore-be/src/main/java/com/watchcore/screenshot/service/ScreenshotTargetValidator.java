package com.watchcore.screenshot.service;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.net.InetAddress;
import java.net.URI;
import java.util.Locale;

@Component
public class ScreenshotTargetValidator {

    @Value("${watchcore.screenshot.allow-private-targets:false}")
    private boolean allowPrivateTargets;

    public void validate(String targetUrl) {
        URI uri;

        try {
            uri = URI.create(targetUrl);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Geçersiz screenshot URL adresi.", exception);
        }

        String scheme = uri.getScheme() == null
                ? ""
                : uri.getScheme().toLowerCase(Locale.ROOT);

        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new IllegalArgumentException("Screenshot yalnızca HTTP veya HTTPS adresleri için alınabilir.");
        }

        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Kimlik bilgisi içeren URL adresleri desteklenmiyor.");
        }

        String host = uri.getHost();

        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Geçerli bir genel ağ adresi gerekli.");
        }

        if (allowPrivateTargets) {
            return;
        }

        if ("localhost".equalsIgnoreCase(host)) {
            throw new IllegalArgumentException("Geçerli bir genel ağ adresi gerekli.");
        }

        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (!isPublicAddress(address)) {
                    throw new IllegalArgumentException("Özel veya yerel ağ adresleri screenshot için kullanılamaz.");
                }
            }
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Screenshot hedef adresi çözümlenemedi.", exception);
        }
    }

    private boolean isPublicAddress(InetAddress address) {
        // Java'nın hazır kontrolleriyle local/private/multicast adresler engellenir.
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }

        byte[] bytes = address.getAddress();

        if (bytes.length == 4) {
            int first = Byte.toUnsignedInt(bytes[0]);
            int second = Byte.toUnsignedInt(bytes[1]);

            //0.x.x.x, 127.x.x.x ve 224+ aralıkları reddedilir.
            if (first == 0 || first == 127 || first >= 224) {
                return false;
            }

            //100.64.0.0/10 CGNAT aralığı reddedilir
            return !(first == 100 && second >= 64 && second <= 127);
        }

        int first = Byte.toUnsignedInt(bytes[0]);

        //IPv6 fc00::/7 unique local address aralığı reddedilir.
        return (first & 0xFE) != 0xFC;
    }
}
