package com.porto.apicurso;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:security_test;MODE=PostgreSQL",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.h2.console.enabled=false",
    "app.cli.enabled=false",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "server.address=127.0.0.1"
})
class ApiCursoApplicationTests {
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/" + path))
                .header("Content-Type", "application/json").method(method, body).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void cursosProtectsCreation() throws Exception {
        var created = request("POST", "api/cursos", """
            {"nome":"synthetic-course","descricao":"fixture"}
            """);
        assertEquals(200, created.statusCode(), created.body());
        var match = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(created.body());
        assertTrue(match.find(), created.body());
        String id = match.group(1);
        var overwrite = request("POST", "api/cursos", """
            {"nome":"changed","descricao":"fixture"}
            """.strip().replaceFirst("\\{", "{\"id\":" + id + ","));
        assertEquals(400, overwrite.statusCode(), overwrite.body());
        assertTrue(request("GET", "api/cursos", null).body().contains("synthetic-course"));
        assertFalse(request("GET", "api/cursos", null).body().contains("changed"));

        var updated = request("PUT", "api/cursos/" + id, """
            {"nome":"synthetic-updated","descricao":"fixture"}
            """);
        assertEquals(200, updated.statusCode(), updated.body());
        assertTrue(request("GET", "api/cursos/" + id, null).body().contains("synthetic-updated"));

        assertEquals(2, request("DELETE", "api/cursos/" + id, null).statusCode() / 100);
        assertEquals("[]", request("GET", "api/cursos", null).body());
    }
}
