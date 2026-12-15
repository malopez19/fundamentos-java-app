package com.banco.bloque3;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

record UsuarioPasarelaDTO(int id, String name, String email) {
}

public class Bloque3Main {

    private static final URI ENDPOINT_USUARIOS = URI.create("https://jsonplaceholder.typicode.com/users");
    private static final ObjectMapper OBJECT_MAPPER = crearObjectMapper();

    public static void main(String[] args) throws Exception {
        System.out.println("=== BANCO: BLOQUE 3 (HTTP CLIENT &amp; JACKSON) ===");

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        // Instanciación del cliente HTTP
        try (client) {
            //Petición GET usando Builder Pattern
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT_USUARIOS.toString()))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            System.out.println("HTTP Status Code: " + status);

            if (status >= 200 && status < 300) {
                List<UsuarioPasarelaDTO> usuarios = OBJECT_MAPPER.readValue(response.body(), new TypeReference<List<UsuarioPasarelaDTO>>() {
                });

                System.out.println("✅ Clientes sincronizados desde la pasarela (" + usuarios.size() + " recibidos):");
                usuarios.stream()
                        .limit(3)
                        .forEach(user -> System.out.println(
                                " -> ID: " + user.id() + " | Nombre: " + user.name() + " | Email: " + user.email()
                        ));
            } else {
                System.err.println("❌ Error en integración HTTP. Status: " + status + " | Body: " + response.body());
            }
        }
    }

    private static ObjectMapper crearObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

}
