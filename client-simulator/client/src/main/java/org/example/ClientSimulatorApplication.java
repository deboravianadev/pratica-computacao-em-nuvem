package client.src.main.java.org.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.Scanner;

public class ClientSimulatorApplication {

    private final HttpClient httpClient;
    private final String edgeBaseUrl;
    private final Scanner scanner;

    public ClientSimulatorApplication(String edgeBaseUrl) {
        this.httpClient = HttpClient.newHttpClient();
        this.edgeBaseUrl = edgeBaseUrl;
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) throws Exception {
        String edgeBaseUrl = System.getenv("EDGE_BASE_URL");

        if (edgeBaseUrl == null || edgeBaseUrl.isBlank()) {
            edgeBaseUrl = "http://192.168.0.10:8081";
        }

        ClientSimulatorApplication app = new ClientSimulatorApplication(edgeBaseUrl);
        app.run();
    }

    public void run() throws Exception {
        System.out.println("=== Simulador de Cliente IoT ===");
        System.out.println("Servidor de borda: " + edgeBaseUrl);
        System.out.println();

        boolean running = true;

        while (running) {
            printMenu();
            String option = scanner.nextLine().trim();

            switch (option) {
                case "1" -> sendSimulatedReadings();
                case "2" -> sendManualReading();
                case "3" -> checkEdgeHealth();
                case "4" -> listEdgeReadings();
                case "0" -> {
                    System.out.println("Encerrando cliente...");
                    running = false;
                }
                default -> System.out.println("Opção inválida. Tente novamente.");
            }

            if (running) {
                System.out.println();
            }
        }
    }

    private void printMenu() {
        System.out.println("----------------------------------------");
        System.out.println("1. Enviar leituras simuladas");
        System.out.println("2. Enviar leitura manual");
        System.out.println("3. Verificar saúde da borda");
        System.out.println("4. Listar leituras na borda");
        System.out.println("0. Sair");
        System.out.print("Escolha uma opção: ");
    }

    private void sendSimulatedReadings() throws Exception {
        Reading[] readings = {
                new Reading("sensor-01", 26.4, "sala"),
                new Reading("sensor-02", 31.2, "cozinha"),
                new Reading("sensor-03", 39.5, "estoque"),
                new Reading("sensor-04", 28.0, "laboratorio"),
                new Reading("sensor-05", 41.1, "freezer")
        };

        System.out.println("Enviando " + readings.length + " leituras simuladas...");

        for (Reading reading : readings) {
            sendReading(reading);
            Thread.sleep(1000);
        }

        System.out.println("Envio simulado finalizado.");
    }

    private void sendManualReading() throws Exception {
        System.out.print("ID do sensor: ");
        String sensorId = scanner.nextLine().trim();

        System.out.print("Temperatura (°C): ");
        String temperaturaInput = scanner.nextLine().trim().replace(',', '.');

        System.out.print("Local: ");
        String local = scanner.nextLine().trim();

        if (sensorId.isBlank() || temperaturaInput.isBlank() || local.isBlank()) {
            System.out.println("Todos os campos são obrigatórios.");
            return;
        }

        double temperatura;
        try {
            temperatura = Double.parseDouble(temperaturaInput);
        } catch (NumberFormatException exception) {
            System.out.println("Temperatura inválida.");
            return;
        }

        sendReading(new Reading(sensorId, temperatura, local));
    }

    private void sendReading(Reading reading) throws Exception {
        String json = buildJson(reading);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(edgeBaseUrl + "/api/edge/readings"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        System.out.println("----------------------------------------");
        System.out.println("Enviando leitura:");
        System.out.println(json);

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Status HTTP: " + response.statusCode());
        System.out.println("Resposta da borda:");
        System.out.println(response.body());
    }

    private void checkEdgeHealth() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(edgeBaseUrl + "/api/edge/health"))
                .GET()
                .build();

        System.out.println("Verificando saúde da borda...");

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Status HTTP: " + response.statusCode());
        System.out.println("Resposta:");
        System.out.println(response.body());
    }

    private void listEdgeReadings() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(edgeBaseUrl + "/api/edge/readings"))
                .GET()
                .build();

        System.out.println("Consultando leituras armazenadas na borda...");

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Status HTTP: " + response.statusCode());
        System.out.println("Resposta:");
        System.out.println(response.body());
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
