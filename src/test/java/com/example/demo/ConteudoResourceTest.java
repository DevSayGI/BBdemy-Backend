package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.example.demo.model.Curso;
import com.example.demo.model.Perfil;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.List;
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

    private Curso curso;
    private Usuario professor;
    private Usuario outroProfessor;
    private String token;
    private String tokenAluno;
    private String tokenOutroProfessor;
    private String tokenAdmin;

    @BeforeEach
    void setUp() {
        professor = criarProfessor("professor");
        outroProfessor = criarProfessor("outro-professor");

        curso = new Curso();
        curso.titulo = "Curso de teste BE-8";
        curso.autorId = professor.id.toString();
        cursoRepository.persist(curso);

        token = Jwt.issuer("bbdemy-app")
                .upn(professor.email)
                .groups(Set.of("PROFESSOR"))
                .sign();
        tokenAluno = Jwt.issuer("bbdemy-app")
                .subject("aluno-teste")
                .groups(Set.of("ALUNO"))
                .sign();
        tokenOutroProfessor = Jwt.issuer("bbdemy-app")
                .upn(outroProfessor.email)
                .groups(Set.of("PROFESSOR"))
                .sign();
        tokenAdmin = Jwt.issuer("bbdemy-app")
                .subject("admin-teste")
                .groups(Set.of("ADMIN"))
                .sign();
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            cursoRepository.deleteById(curso.id);
        }
        if (professor != null && professor.id != null) {
            professor.delete();
        }
        if (outroProfessor != null && outroProfessor.id != null) {
            outroProfessor.delete();
        }
    }

    @Test
    void deveCriarAulaComConteudoDeVideoERetornar201() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(201)
                .body("titulo", equalTo("Aula de introdução"))
                .body("ordem", equalTo(1))
                .body("conteudos[0].tipo", equalTo("VIDEO"));
    }

    @Test
    void deveRetornar404QuandoCursoNaoExisteComPayloadValido() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar404QuandoCursoNaoExisteMesmoComPayloadInvalido() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(Map.of("titulo", "", "ordem", -1, "conteudos", List.of()))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar404AoAdicionarConteudoQuandoCursoNaoExiste() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(conteudo("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        new ObjectId().toString(), new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar403QuandoOutroProfessorTentaCriarAulaOuConteudo() {
        String aulaId = criarAulaComVideo();

        given()
                .auth().oauth2(tokenOutroProfessor)
                .contentType("application/json")
                .body(payloadAula(2, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(403);

        given()
                .auth().oauth2(tokenOutroProfessor)
                .contentType("application/json")
                .body(conteudo("TEXTO", 2, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), aulaId)
        .then()
                .statusCode(403);
    }

    @Test
    void administradorPodeCriarAulaEConteudoEmCursoDeOutroProfessor() {
        String aulaId = given()
                .auth().oauth2(tokenAdmin)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(201)
                .extract()
                .path("id");

        given()
                .auth().oauth2(tokenAdmin)
                .contentType("application/json")
                .body(conteudo("TEXTO", 2, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), aulaId)
        .then()
                .statusCode(201);
    }

    @Test
    void deveRetornar400QuandoAulaNaoPossuiConteudoDeVideo() {
        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("TEXTO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    void deveAdicionarConteudoNaoVideoQuandoAulaJaPossuiVideo() {
        String aulaId = criarAulaComVideo();

        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(conteudo("TEXTO", 2, "https://cdn.example.com/material/aula.pdf"))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), aulaId)
        .then()
                .statusCode(201)
                .body("tipo", equalTo("TEXTO"));
    }

    @Test
    void deveRetornar400QuandoUrlDoConteudoNaoEAbsolutaHttpOuHttps() {
        String aulaId = criarAulaComVideo();

        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(conteudo("TEXTO", 2, "arquivo.mp4"))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), aulaId)
        .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar400QuandoOrdemDaAulaJaExisteNoCurso() {
        criarAulaComVideo();

        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar400QuandoOrdemDoConteudoJaExisteNaAula() {
        String aulaId = criarAulaComVideo();

        given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(conteudo("TEXTO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), aulaId)
        .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar401NasRotasDeAulaEConteudoSemToken() {
        given()
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(401);

        given()
                .contentType("application/json")
                .body(conteudo("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), new ObjectId().toString())
        .then()
                .statusCode(401);
    }

    @Test
    void deveRetornar403NasRotasDeAulaEConteudoParaPerfilAluno() {
        given()
                .auth().oauth2(tokenAluno)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(403);

        given()
                .auth().oauth2(tokenAluno)
                .contentType("application/json")
                .body(conteudo("VIDEO", 1, null))
        .when()
                .post("/api/v1/courses/{courseId}/aulas/{aulaId}/contents",
                        curso.id.toString(), new ObjectId().toString())
        .then()
                .statusCode(403);
    }

    // Desde o BE-10, POST /cursos exige PROFESSOR/ADMIN, começa como RASCUNHO e salva as aulas enviadas
    // (a curadoria cria o curso já com aulas para mandar direto para revisão).
    @Test
    void deveSalvarAulasEnviadasNaCriacaoDoCurso() {
        String titulo = "Curso com aulas na criacao " + new ObjectId();
        Map<String, Object> request = new HashMap<>();
        request.put("titulo", titulo);
        request.put("descricao", "Curso criado pelo teste");
        request.put("aulas", List.of(payloadAula(1, conteudo("TEXTO", 1, null))));

        try {
            given()
                    .auth().oauth2(token)
                    .contentType("application/json")
                    .body(request)
            .when()
                    .post("/cursos")
            .then()
                    .statusCode(201)
                    .body("status", equalTo("RASCUNHO"))
                    .body("autorId", equalTo(professor.id.toString()));

            Curso cursoCriado = cursoRepository.find("titulo", titulo).firstResult();
            org.junit.jupiter.api.Assertions.assertNotNull(cursoCriado);
            org.junit.jupiter.api.Assertions.assertEquals(1, cursoCriado.aulas.size());
            org.junit.jupiter.api.Assertions.assertEquals(
                    professor.id.toString(), cursoCriado.autorId);
        } finally {
            cursoRepository.delete("titulo", titulo);
        }
    }

    private String criarAulaComVideo() {
        return given()
                .auth().oauth2(token)
                .contentType("application/json")
                .body(payloadAula(1, conteudo("VIDEO", 1, null)))
        .when()
                .post("/api/v1/courses/{courseId}/aulas", curso.id.toString())
        .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private Usuario criarProfessor(String prefixo) {
        Usuario usuario = new Usuario();
        usuario.nome = prefixo;
        usuario.email = prefixo + "." + new ObjectId() + "@teste.com";
        usuario.perfil = Perfil.PROFESSOR;
        usuario.persist();
        return usuario;
    }

    private Map<String, Object> payloadAula(int ordem, Map<String, Object> conteudo) {
        return Map.of(
                "titulo", "Aula de introdução",
                "ordem", ordem,
                "conteudos", List.of(conteudo));
    }

    private Map<String, Object> conteudo(String tipo, int ordem, String urlMaterial) {
        Map<String, Object> conteudo = new HashMap<>();
        conteudo.put("titulo", "Conteúdo " + ordem);
        conteudo.put("tipo", tipo);
        conteudo.put("ordem", ordem);
        if (urlMaterial != null) {
            conteudo.put("urlMaterial", urlMaterial);
        }
        return conteudo;
    }
}
