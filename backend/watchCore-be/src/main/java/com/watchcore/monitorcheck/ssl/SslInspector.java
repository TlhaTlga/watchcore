package com.watchcore.monitorcheck.ssl;

import com.watchcore.monitorcheck.model.SslInspectionData;
import org.springframework.stereotype.Component;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
public class SslInspector {

    public SslInspectionData inspect(
            String url,
            int timeoutMillis
    ) {
        URI uri = URI.create(url);

        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            return null;
        }

        String host = uri.getHost();
        int port = uri.getPort() == -1 ? 443 : uri.getPort();

        try {
            HandshakeData trustedHandshake = performHandshake(
                    host,
                    port,
                    timeoutMillis,
                    (SSLSocketFactory) SSLSocketFactory.getDefault(),
                    true
            );

            return assessCertificate(
                    trustedHandshake.certificate(),
                    true,
                    true,
                    trustedHandshake.protocol(),
                    trustedHandshake.cipherSuite(),
                    null
            );
        } catch (Exception trustedException) {
            return inspectUntrustedCertificate(
                    host,
                    port,
                    timeoutMillis,
                    trustedException
            );
        }
    }

    SslInspectionData assessCertificate(
            X509Certificate certificate,
            boolean trusted,
            boolean hostnameValid,
            String protocol,
            String cipherSuite,
            Exception handshakeException
    ) {
        LocalDateTime validFrom = toLocalDateTime(
                certificate.getNotBefore()
        );
        LocalDateTime validUntil = toLocalDateTime(
                certificate.getNotAfter()
        );
        long daysRemaining = ChronoUnit.DAYS.between(
                LocalDateTime.now(),
                validUntil
        );
        String errorType = null;
        String errorMessage = null;
        boolean dateValid = true;

        try {
            certificate.checkValidity();
        } catch (CertificateExpiredException exception) {
            dateValid = false;
            errorType = "SSL_EXPIRED";
            errorMessage = "SSL sertifikasının geçerlilik süresi sona ermiş.";
        } catch (CertificateNotYetValidException exception) {
            dateValid = false;
            errorType = "SSL_NOT_YET_VALID";
            errorMessage = "SSL sertifikasının geçerlilik süresi henüz başlamamış.";
        }

        if (dateValid && !hostnameValid) {
            errorType = "SSL_HOSTNAME_MISMATCH";
            errorMessage = "SSL sertifikası izlenen alan adıyla eşleşmiyor.";
        } else if (dateValid && hostnameValid && !trusted) {
            errorType = "SSL_UNTRUSTED";
            errorMessage = handshakeException == null
                    ? "SSL sertifika zinciri güvenilir değil."
                    : safeMessage(
                            handshakeException,
                            "SSL sertifika zinciri güvenilir değil."
                    );
        }

        return SslInspectionData.builder()
                .valid(dateValid && trusted && hostnameValid)
                .trusted(trusted)
                .hostnameValid(hostnameValid)
                .validFrom(validFrom)
                .validUntil(validUntil)
                .daysRemaining(daysRemaining)
                .issuer(certificate.getIssuerX500Principal().getName())
                .subject(certificate.getSubjectX500Principal().getName())
                .serialNumber(certificate.getSerialNumber().toString(16))
                .protocol(protocol)
                .cipherSuite(cipherSuite)
                .errorType(errorType)
                .errorMessage(errorMessage)
                .build();
    }

    private SslInspectionData inspectUntrustedCertificate(
            String host,
            int port,
            int timeoutMillis,
            Exception trustedException
    ) {
        try {
            HandshakeData diagnosticHandshake = performHandshake(
                    host,
                    port,
                    timeoutMillis,
                    createDiagnosticSocketFactory(),
                    false
            );
            HostnameVerifier hostnameVerifier =
                    HttpsURLConnection.getDefaultHostnameVerifier();
            boolean hostnameValid = hostnameVerifier.verify(
                    host,
                    diagnosticHandshake.session()
            );

            return assessCertificate(
                    diagnosticHandshake.certificate(),
                    false,
                    hostnameValid,
                    diagnosticHandshake.protocol(),
                    diagnosticHandshake.cipherSuite(),
                    trustedException
            );
        } catch (Exception diagnosticException) {
            return SslInspectionData.builder()
                    .valid(false)
                    .trusted(false)
                    .hostnameValid(false)
                    .errorType("SSL_HANDSHAKE_FAILED")
                    .errorMessage(safeMessage(
                            diagnosticException,
                            "TLS bağlantısı kurulamadı."
                    ))
                    .build();
        }
    }

    private HandshakeData performHandshake(
            String host,
            int port,
            int timeoutMillis,
            SSLSocketFactory socketFactory,
            boolean verifyHostname
    ) throws Exception {
        try (Socket rawSocket = new Socket()) {
            rawSocket.connect(
                    new InetSocketAddress(host, port),
                    timeoutMillis
            );
            rawSocket.setSoTimeout(timeoutMillis);

            try (SSLSocket sslSocket =
                         (SSLSocket) socketFactory.createSocket(
                                 rawSocket,
                                 host,
                                 port,
                                 true
                         )) {
                sslSocket.setSoTimeout(timeoutMillis);

                if (verifyHostname) {
                    SSLParameters sslParameters =
                            sslSocket.getSSLParameters();
                    sslParameters.setEndpointIdentificationAlgorithm(
                            "HTTPS"
                    );
                    sslSocket.setSSLParameters(sslParameters);
                }

                sslSocket.startHandshake();
                SSLSession session = sslSocket.getSession();
                Certificate[] certificates =
                        session.getPeerCertificates();

                if (certificates.length == 0
                        || !(certificates[0]
                        instanceof X509Certificate certificate)) {
                    throw new IllegalStateException(
                            "Sunucu X.509 sertifikası göndermedi."
                    );
                }

                return new HandshakeData(
                        certificate,
                        session.getProtocol(),
                        session.getCipherSuite(),
                        session
                );
            }
        }
    }

    private SSLSocketFactory createDiagnosticSocketFactory()
            throws Exception {
        X509TrustManager trustManager = new X509TrustManager() {
            @Override
            public void checkClientTrusted(
                    X509Certificate[] chain,
                    String authType
            ) {
            }

            @Override
            public void checkServerTrusted(
                    X509Certificate[] chain,
                    String authType
            ) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(
                null,
                new TrustManager[]{trustManager},
                new SecureRandom()
        );
        return sslContext.getSocketFactory();
    }

    private LocalDateTime toLocalDateTime(java.util.Date date) {
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    private String safeMessage(
            Exception exception,
            String fallback
    ) {
        String message = exception.getMessage();
        return message == null || message.isBlank()
                ? fallback
                : message;
    }

    private record HandshakeData(
            X509Certificate certificate,
            String protocol,
            String cipherSuite,
            SSLSession session
    ) {
    }
}
