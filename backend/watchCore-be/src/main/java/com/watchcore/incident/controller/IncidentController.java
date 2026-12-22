package com.watchcore.incident.controller;

import com.watchcore.incident.dto.IncidentEventResponse;
import com.watchcore.incident.dto.IncidentResponse;
import com.watchcore.incident.service.IncidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @GetMapping
    public ResponseEntity<List<IncidentResponse>>
    getCurrentUserIncidents(Authentication authentication) {
        return ResponseEntity.ok(
                incidentService.getCurrentUserIncidents(
                        authentication.getName()
                )
        );
    }

    @GetMapping("/monitors/{monitorId}")
    public ResponseEntity<List<IncidentResponse>> getMonitorIncidents(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        return ResponseEntity.ok(
                incidentService.getMonitorIncidents(
                        authentication.getName(),
                        monitorId
                )
        );
    }

    @GetMapping("/{incidentId}")
    public ResponseEntity<IncidentResponse> getIncident(
            Authentication authentication,
            @PathVariable UUID incidentId
    ) {
        return ResponseEntity.ok(
                incidentService.getIncident(
                        authentication.getName(),
                        incidentId
                )
        );
    }

    @GetMapping("/{incidentId}/events")
    public ResponseEntity<List<IncidentEventResponse>>
    getIncidentEvents(
            Authentication authentication,
            @PathVariable UUID incidentId
    ) {
        return ResponseEntity.ok(
                incidentService.getIncidentEvents(
                        authentication.getName(),
                        incidentId
                )
        );
    }

    @PatchMapping("/{incidentId}/acknowledge")
    public ResponseEntity<IncidentResponse> acknowledgeIncident(
            Authentication authentication,
            @PathVariable UUID incidentId
    ) {
        return ResponseEntity.ok(
                incidentService.acknowledgeIncident(
                        authentication.getName(),
                        incidentId
                )
        );
    }
}
