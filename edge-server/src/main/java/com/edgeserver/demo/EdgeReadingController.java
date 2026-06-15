package com.edgeserver.demo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/edge")
public class EdgeReadingController {

    private final RestClient cloudRestClient;
    private final List<EdgeStoredReading> localReadings = new CopyOnWriteArrayList<>();

    public EdgeReadingController(RestClient cloudRestClient) {
        this.cloudRestClient = cloudRestClient;
    }

    @GetMapping("/health")
    public EdgeHealthResponse health() {
        return new EdgeHealthResponse(
                "online",
                "edge-server",
                "Servidor de borda rodando no notebook",
                LocalDateTime.now().toString()
        );
    }

    @PostMapping("/readings")
    public ResponseEntity<EdgeResponse> receiveFromClient(@RequestBody RawReadingRequest request) {
        String validationError = validate(request);

        if (validationError != null) {
            EdgeResponse response = new EdgeResponse(
                    "erro",
                    validationError,
                    null,
                    null,
                    "NAO_ENVIADO",
                    null
            );

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        String edgeReceivedAt = LocalDateTime.now().toString();
        String status = classifyTemperature(request.temperatura());
        String edgeProcessedAt = LocalDateTime.now().toString();

        ProcessedReadingToCloud processedReading = new ProcessedReadingToCloud(
                request.sensorId(),
                request.temperatura(),
                request.local(),
                status,
                true,
                edgeReceivedAt,
                edgeProcessedAt
        );

        EdgeStoredReading localReading = new EdgeStoredReading(
                UUID.randomUUID().toString(),
                request.sensorId(),
                request.temperatura(),
                request.local(),
                status,
                edgeReceivedAt,
                edgeProcessedAt
        );

        localReadings.add(localReading);

        try {
            CloudResponse cloudResponse = cloudRestClient.post()
                    .uri("/api/cloud/readings")
                    .body(processedReading)
                    .retrieve()
                    .body(CloudResponse.class);

            EdgeResponse response = new EdgeResponse(
                    "processado",
                    "Dado recebido, processado na borda e enviado para a nuvem",
                    status,
                    localReading.id(),
                    "ENVIADO",
                    cloudResponse
            );

            return ResponseEntity.ok(response);
        } catch (Exception exception) {
            EdgeResponse response = new EdgeResponse(
                    "processado_com_falha_no_envio",
                    "Dado foi processado na borda, mas não foi possível enviar para a nuvem",
                    status,
                    localReading.id(),
                    "FALHA",
                    new CloudResponse(
                            "erro",
                            exception.getMessage(),
                            null,
                            null
                    )
            );

            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
        }
    }

    @GetMapping("/readings")
    public List<EdgeStoredReading> listLocalReadings() {
        return localReadings;
    }

    private String validate(RawReadingRequest request) {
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

        return null;
    }

    private String classifyTemperature(Double temperature) {
        if (temperature >= 38.0) {
            return "ALERTA";
        }

        if (temperature >= 30.0) {
            return "ATENCAO";
        }

        return "NORMAL";
    }
}

record RawReadingRequest(
        String sensorId,
        Double temperatura,
        String local
) {
}

record ProcessedReadingToCloud(
        String sensorId,
        Double temperatura,
        String local,
        String status,
        Boolean processedAtEdge,
        String edgeReceivedAt,
        String edgeProcessedAt
) {
}

record EdgeStoredReading(
        String id,
        String sensorId,
        Double temperatura,
        String local,
        String status,
        String edgeReceivedAt,
        String edgeProcessedAt
) {
}

record EdgeResponse(
        String status,
        String mensagem,
        String classificacaoTemperatura,
        String localReadingId,
        String cloudDeliveryStatus,
        CloudResponse cloudResponse
) {
}

record CloudResponse(
        String status,
        String mensagem,
        String readingId,
        Integer totalStored
) {
}

record EdgeHealthResponse(
        String status,
        String service,
        String description,
        String checkedAt
) {
}