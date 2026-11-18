package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.repository.CursoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class CuradoriaResourceTest {

    @Inject
    CursoRepository cursoRepository;

    private final List<Curso> cursosTeste = new ArrayList<>();
    private Curso cursoPendente;

    @BeforeEach
    void setUp() {
        cursoPendente = criarCurso("Curso pendente BE-10", StatusCurso.PENDENTE);
    }

    @AfterEach
    void tearDown() {
        cursosTeste.stream()
                .filter(curso -> curso.id != null)
                .forEach(curso -> cursoRepository.deleteById(curso.id));
        cursosTeste.clear();
    }

    @Test
    void deveCriarCursoComStatusPendenteMesmoSeRequestEnviarStatus() {
        String titulo = "Novo curso BE-10 " + new ObjectId();
        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", titulo,
                        "descricao", "Aguardando curadoria",
                        "autorId", "autor-teste",
                        "categoria", "Tecnologia",
                        "status", "APROVADO"))
        .when()
                .post("/cursos")
        .then()
                .statusCode(201)
                .body("titulo", equalTo(titulo))
                .body("status", equalTo("EM_REVISAO"));

        Curso criado = cursoRepository.find("titulo", titulo).firstResult();
        org.junit.jupiter.api.Assertions.assertNotNull(criado);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.PENDENTE, criado.status);
        cursosTeste.add(criado);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveListarSomenteCursosPendentes() {
        Curso aprovado = criarCurso("Curso aprovado BE-10", StatusCurso.APROVADO);
        Curso rejeitado = criarCurso("Curso rejeitado BE-10", StatusCurso.REJEITADO);

        given()
        .when()
                .get("/cursos/pendentes")
        .then()
                .statusCode(200)
                .body("id", hasItem(cursoPendente.id.toString()))
                .body("id", not(hasItem(aprovado.id.toString())))
                .body("id", not(hasItem(rejeitado.id.toString())))
                .body("find { it.id == '%s' }.status".formatted(cursoPendente.id), equalTo("EM_REVISAO"));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveAprovarCursoEAtualizarRespostaEDocumento() {
        given()
        .when()
                .post("/cursos/{courseId}/aprovar", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(cursoPendente.id.toString()))
                .body("status", equalTo("PUBLICADO"));

        Curso atualizado = cursoRepository.findById(cursoPendente.id);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.APROVADO, atualizado.status);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveRejeitarCursoEAtualizarRespostaEDocumento() {
        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("REJEITADO"));

        Curso atualizado = cursoRepository.findById(cursoPendente.id);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.REJEITADO, atualizado.status);
    }

    @Test
    @TestSecurity(user = "instrutor-teste", roles = "PROFESSOR")
    void deveRetornar403ParaInstrutorNasTresRotas() {
        given()
        .when()
                .get("/cursos/pendentes")
        .then()
                .statusCode(403);

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", cursoPendente.id.toString())
        .then()
                .statusCode(403);

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoPendente.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    void deveRetornar401SemAutenticacaoNasTresRotas() {
        given()
        .when()
                .get("/cursos/pendentes")
        .then()
                .statusCode(401);

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", cursoPendente.id.toString())
        .then()
                .statusCode(401);

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoPendente.id.toString())
        .then()
                .statusCode(401);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveRetornar404ParaCursoInexistenteE400ParaIdsInvalidos() {
        String idInexistente = new ObjectId().toString();

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", idInexistente)
        .then()
                .statusCode(404);

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", idInexistente)
        .then()
                .statusCode(404);

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", "id-invalido")
        .then()
                .statusCode(400);

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", "id-invalido")
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void endpointsQueRetornamCursoIncluemStatus() {
        Curso cursoPublico = criarCurso("Curso aprovado para DTO", StatusCurso.APROVADO);
        Curso cursoParaRejeitar = criarCurso("Curso pendente para rejeição", StatusCurso.PENDENTE);

        given()
        .when()
                .get("/cursos/pendentes")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.status".formatted(cursoPendente.id), equalTo("EM_REVISAO"));

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("PUBLICADO"));

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoParaRejeitar.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("REJEITADO"));

        given()
        .when()
                .get("/cursos")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.status".formatted(cursoPublico.id), equalTo("APROVADO"));

        given()
        .when()
                .get("/cursos/{id}", cursoPublico.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("PUBLICADO"));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void naoDeveAvaliarCursoForaDeRevisao() {
        Curso aprovado = criarCurso("Curso já aprovado", StatusCurso.APROVADO);

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", aprovado.id.toString())
        .then()
                .statusCode(400);

        given()
        .when()
                .post("/cursos/{courseId}/rejeitar", aprovado.id.toString())
        .then()
                .statusCode(400);
    }

    private Curso criarCurso(String titulo, StatusCurso status) {
        Curso curso = new Curso();
        curso.titulo = titulo + " " + new ObjectId();
        curso.status = status;
        cursoRepository.persist(curso);
        cursosTeste.add(curso);
        return curso;
    }
}
