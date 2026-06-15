package org.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;

public class ClientSimulatorApplication {

    public static void main(String[] args) throws Exception {
        String edgeBaseUrl = System.getenv("EDGE_API_BASE_URL");

        if (edgeBaseUrl == null || edgeBaseUrl.isBlank()) {
            edgeBaseUrl = "http://localhost:8081";
        }

        HttpClient client = HttpClient.newHttpClient();

        Reading[] readings = {
                new Reading("sensor-01", 26.4, "sala"),
                new Reading("sensor-02", 31.2, "cozinha"),
                new Reading("sensor-03", 39.5, "estoque"),
                new Reading("sensor-04", 28.0, "laboratorio"),
                new Reading("sensor-05", 41.1, "freezer")
        };

        System.out.println("Cliente iniciado");
        System.out.println("Enviando dados para a borda em: " + edgeBaseUrl);

        for (Reading reading : readings) {
            String json = buildJson(reading);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(edgeBaseUrl + "/api/edge/readings"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            System.out.println("----------------------------------------");
            System.out.println("Enviando leitura:");
            System.out.println(json);

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("Status HTTP recebido: " + response.statusCode());
            System.out.println("Resposta da borda:");
            System.out.println(response.body());

            Thread.sleep(1000);
        }

        System.out.println("----------------------------------------");
        System.out.println("Envio finalizado");
    }

    private static String buildJson(Reading reading) {
        return String.format(
                Locale.US,
                """
                {
                  "sensorId": "%s",
                  "temperatura": %.2f,
                  "local": "%s"
                }
                """,
                reading.sensorId(),
                reading.temperatura(),
                reading.local()
        );
    }
}

record Reading(
        String sensorId,
        Double temperatura,
        String local
) {
}