package com.watchcore.serveragent.controller;

import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import com.watchcore.serveragent.dto.AgentMetricsRequest;
import com.watchcore.serveragent.dto.AgentStatusResponse;
import com.watchcore.serveragent.dto.AgentTokenResponse;
import com.watchcore.serveragent.service.ServerAgentCredentialService;
import com.watchcore.serveragent.service.ServerAgentMetricsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ServerAgentController {

    //sabit header adı
    private static final String AGENT_TOKEN_HEADER =
            "X-WatchCore-Agent-Token";

    private final ServerAgentCredentialService credentialService;

    private final ServerAgentMetricsService metricsService;

    @PostMapping("/api/v1/monitors/{monitorId}/agent-token")
    public ResponseEntity<AgentTokenResponse> provisionToken(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        //token üretme isteğini alır. service katmanına gönderir.
        return ResponseEntity.ok(
                credentialService.provision(
                        authentication.getName(),
                        monitorId
                )
        );
    }

    @GetMapping("/api/v1/monitors/{monitorId}/agent")
    public ResponseEntity<AgentStatusResponse> getAgentStatus(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        return ResponseEntity.ok(
                //controller authenticationu name service'e geçiriyor. ownerShip validation service katmanında yapılıyor.
                credentialService.getStatus(
                        authentication.getName(),
                        monitorId
                )
        );
    }


    //monitorun agent tokenini iptal etmek için kullanıllır.
    @DeleteMapping("/api/v1/monitors/{monitorId}/agent-token")
    public ResponseEntity<Void> revokeToken(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        credentialService.revoke(
                authentication.getName(),
                monitorId
        );

        return ResponseEntity.noContent().build();
    }

    //python agent dosyasını kullanıcıya indirtmek için kullanılır.
    @GetMapping("/api/v1/agent/download")
    public ResponseEntity<Resource> downloadAgent() {
        Resource resource = new ClassPathResource("agent/watchcore_agent.py");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/x-python"))
                .header(
                        //dosya ekranda açılmayacak indirme dosyası olarak verilecek.
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=watchcore_agent.py"
                )
                .body(resource);//dosya kendisini response body olarak döndürür.
    }

    //agentin gönderdiği server metrics verisini backende almak içi kullanılır.
    @PostMapping("/api/v1/agent/metrics")
    public ResponseEntity<MonitorCheckResponse> ingestMetrics(
            @RequestHeader(
                    name = AGENT_TOKEN_HEADER,//koruma sağlar jwt token yerine sabit metin.
                    required = false//hedef yoksa spirng direkt 400 status code vermez. service kendi hata mesajını yönetir.
            ) String agentToken,
            @Valid @RequestBody AgentMetricsRequest request //body agent metrics request nesnesine dönüştürlür. @valid ile anotasyonları çalıştırır.
    ) {
        return ResponseEntity.ok(
                metricsService.ingest(agentToken, request)
        );
    }
}
