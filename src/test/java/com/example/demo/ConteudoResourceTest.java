package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.example.demo.model.Curso;
import com.example.demo.repository.ConteudoRepository;
import com.example.demo.repository.CursoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ConteudoResourceTest {

    @Inject
    CursoRepository cursoRepository;

    @Inject
    ConteudoRepository conteudoRepository;

    private Curso curso;
    private String token;

    @BeforeEach
    void setUp() {
        curso = new Curso();
        curso.titulo = "Curso de teste BE-8";
        cursoRepository.persist(curso);

        token = Jwt.issuer("bbdemy-app")
                .subject("professor-teste")
                .groups(Set.of("PROFESSOR"))
                .sign();
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            conteudoRepository.delete("cursoId", curso.id);
            cursoRepository.deleteById(curso.id);
        }
    }

    @Test
    void deveCriarConteudoERetornar201() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(201)
                .body("titulo", equalTo("Aula de vídeo"))
                .body("ordem", equalTo(1))
                .body("cursoId", equalTo(curso.id.toString()));
    }

    @Test
    void deveRetornar404QuandoCursoNaoExisteComPayloadValido() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/contents", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar404QuandoCursoNaoExisteMesmoComPayloadInvalido() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(Map.of("titulo", "", "tipo", "TEXTO", "ordem", -1))
        .when()
                .post("/api/v1/courses/{courseId}/contents", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar400QuandoAulaNaoTemVideo() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("TEXTO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar400QuandoUrlDeMaterialNaoEAbsolutaHttpOuHttps() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("TEXTO", 1, "arquivo.mp4"))
        .when()
                .post("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar400QuandoOrdemJaExisteNoCurso() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(201);

        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payload("TEXTO", 1, "https://cdn.example.com/material/aula.mp4"))
        .when()
                .post("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(400);
    }

    private Map<String, Object> payload(String tipo, int ordem, String urlMaterial) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("titulo", "Aula de vídeo");
        payload.put("tipo", tipo);
        payload.put("ordem", ordem);
        if (urlMaterial != null) {
            payload.put("urlMaterial", urlMaterial);
        }
        return payload;
    }
}
