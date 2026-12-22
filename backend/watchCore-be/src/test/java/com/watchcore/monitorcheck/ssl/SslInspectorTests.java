package com.watchcore.monitorcheck.ssl;

import com.watchcore.monitorcheck.model.SslInspectionData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.security.auth.x500.X500Principal;
import java.math.BigInteger;
import java.security.cert.CertificateExpiredException;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SslInspectorTests {

    private SslInspector sslInspector;

    @BeforeEach
    void setUp() {
        sslInspector = new SslInspector();
    }

    @Test
    void acceptsTrustedValidCertificateForMatchingHostname()
            throws Exception {
        X509Certificate certificate = certificateValidForDays(90);

        SslInspectionData result =
                sslInspector.assessCertificate(
                        certificate,
                        true,
                        true,
                        "TLSv1.3",
                        "TLS_AES_256_GCM_SHA384",
                        null
                );

        assertTrue(result.getValid());
        assertTrue(result.getTrusted());
        assertTrue(result.getHostnameValid());
        assertEquals("TLSv1.3", result.getProtocol());
    }

    @Test
    void rejectsExpiredCertificate() throws Exception {
        X509Certificate certificate = certificateValidForDays(-1);
        doThrow(new CertificateExpiredException())
                .when(certificate)
                .checkValidity();

        SslInspectionData result =
                sslInspector.assessCertificate(
                        certificate,
                        false,
                        true,
                        "TLSv1.2",
                        "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
                        new RuntimeException("PKIX failed")
                );

        assertFalse(result.getValid());
        assertEquals("SSL_EXPIRED", result.getErrorType());
    }

    @Test
    void distinguishesHostnameMismatchFromTrustFailure()
            throws Exception {
        X509Certificate certificate = certificateValidForDays(90);

        SslInspectionData result =
                sslInspector.assessCertificate(
                        certificate,
                        false,
                        false,
                        "TLSv1.3",
                        "TLS_AES_256_GCM_SHA384",
                        new RuntimeException("No subject alternative name")
                );

        assertFalse(result.getValid());
        assertEquals(
                "SSL_HOSTNAME_MISMATCH",
                result.getErrorType()
        );
    }

    @Test
    void reportsUntrustedCertificateChain() throws Exception {
        X509Certificate certificate = certificateValidForDays(90);

        SslInspectionData result =
                sslInspector.assessCertificate(
                        certificate,
                        false,
                        true,
                        "TLSv1.3",
                        "TLS_AES_256_GCM_SHA384",
                        new RuntimeException("PKIX path building failed")
                );

        assertFalse(result.getValid());
        assertEquals("SSL_UNTRUSTED", result.getErrorType());
    }

    private X509Certificate certificateValidForDays(
            long days
    ) throws Exception {
        X509Certificate certificate = mock(X509Certificate.class);
        Instant now = Instant.now();
        when(certificate.getNotBefore())
                .thenReturn(Date.from(now.minus(30, ChronoUnit.DAYS)));
        when(certificate.getNotAfter())
                .thenReturn(Date.from(now.plus(days, ChronoUnit.DAYS)));
        when(certificate.getIssuerX500Principal())
                .thenReturn(new X500Principal("CN=WatchCore Test CA"));
        when(certificate.getSubjectX500Principal())
                .thenReturn(new X500Principal("CN=example.com"));
        when(certificate.getSerialNumber())
                .thenReturn(BigInteger.valueOf(123456));
        return certificate;
    }
}
