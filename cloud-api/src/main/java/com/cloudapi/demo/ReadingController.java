package com.cloudapi.demo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/cloud")
public class ReadingController {

    private final List<StoredReading> readings = new CopyOnWriteArrayList<>();

    @GetMapping("/health")
    public CloudHealthResponse health() {
        return new CloudHealthResponse(
                "online",
                "cloud-api",
                "Render",
                LocalDateTime.now().toString()
        );
    }

    @PostMapping("/readings")
    public ResponseEntity<CloudReceiveResponse> receiveReading(@RequestBody ProcessedReadingRequest request) {
        String validationError = validate(request);

        if (validationError != null) {
            CloudReceiveResponse response = new CloudReceiveResponse(
                    "erro",
                    validationError,
                    null,
                    readings.size()
            );

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        StoredReading storedReading = new StoredReading(
                UUID.randomUUID().toString(),
                request.sensorId(),
                request.temperatura(),
                request.local(),
                request.status(),
                request.processedAtEdge(),
                request.edgeReceivedAt(),
                request.edgeProcessedAt(),
                LocalDateTime.now().toString()
        );

        readings.add(storedReading);

        CloudReceiveResponse response = new CloudReceiveResponse(
                "recebido",
                "Dado processado na borda foi recebido pela nuvem",
                storedReading.id(),
                readings.size()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/readings")
    public List<StoredReading> listReadings() {
        return readings;
    }

    @GetMapping("/summary")
    public CloudSummaryResponse summary() {
        long normal = readings.stream()
                .filter(reading -> "NORMAL".equals(reading.status()))
                .count();

        long atencao = readings.stream()
                .filter(reading -> "ATENCAO".equals(reading.status()))
                .count();

        long alerta = readings.stream()
                .filter(reading -> "ALERTA".equals(reading.status()))
                .count();

        return new CloudSummaryResponse(
                readings.size(),
                normal,
                atencao,
                alerta
        );
    }

    private String validate(ProcessedReadingRequest request) {
        if (request == null) {
            return "Corpo da requisição não foi enviado";
        }

        if (request.sensorId() == null || request.sensorId().isBlank()) {
            return "sensorId é obrigatório";
        }

        if (request.temperatura() == null) {
            return "temperatura é obrigatória";
        }

        if (request.local() == null || request.local().isBlank()) {
            return "local é obrigatório";
        }

        if (request.status() == null || request.status().isBlank()) {
            return "status é obrigatório";
        }

        if (request.processedAtEdge() == null || !request.processedAtEdge()) {
            return "processedAtEdge deve ser true";
        }

        return null;
    }
}

record ProcessedReadingRequest(
        String sensorId,
        Double temperatura,
        String local,
        String status,
        Boolean processedAtEdge,
        String edgeReceivedAt,
        String edgeProcessedAt
) {
}

record StoredReading(
        String id,
        String sensorId,
        Double temperatura,
        String local,
        String status,
        Boolean processedAtEdge,
        String edgeReceivedAt,
        String edgeProcessedAt,
        String cloudReceivedAt
) {
}

record CloudReceiveResponse(
        String status,
        String mensagem,
        String readingId,
        Integer totalStored
) {
}

record CloudHealthResponse(
        String status,
        String service,
        String provider,
        String checkedAt
) {
}

record CloudSummaryResponse(
        Integer total,
        Long normal,
        Long atencao,
        Long alerta
) {
}