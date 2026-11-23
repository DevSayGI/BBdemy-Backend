package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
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

    private static final String PROFESSOR_EMAIL = "professor.be10@teste.com";

    @Inject
    CursoRepository cursoRepository;

    private final List<Curso> cursosTeste = new ArrayList<>();
    private Curso cursoPendente;
    private Usuario professor;

    @BeforeEach
    void setUp() {
        removerProfessorAnterior();
        professor = new Usuario();
        professor.nome = "Professor BE-10";
        professor.email = PROFESSOR_EMAIL;
        professor.perfil = Perfil.PROFESSOR;
        professor.persist();
        cursoPendente = criarCurso("Curso pendente BE-10", StatusCurso.EM_REVISAO);
    }

    @AfterEach
    void tearDown() {
        cursosTeste.stream()
                .filter(curso -> curso.id != null)
                .forEach(curso -> cursoRepository.deleteById(curso.id));
        cursosTeste.clear();
        removerProfessorAnterior();
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveCriarCursoComoEmRevisaoEUsarAutorDoToken() {
        String titulo = "Novo curso BE-10 " + new ObjectId();
        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", titulo,
                        "descricao", "Aguardando curadoria",
                        "autorId", "autor-ignorado",
                        "categoria", "Tecnologia",
                        "status", "EM_REVISAO",
                        "aulas", List.of(aulaComVideo())))
        .when()
                .post("/cursos")
        .then()
                .statusCode(201)
                .body("titulo", equalTo(titulo))
                .body("status", equalTo("EM_REVISAO"))
                .body("enviadoEm", not(nullValue()))
                .body("historico[0].tipo", equalTo("CRIADO"))
                .body("historico[1].tipo", equalTo("ENVIADO"))
                .body("historico[1].em", not(nullValue()));

        Curso criado = cursoRepository.find("titulo", titulo).firstResult();
        org.junit.jupiter.api.Assertions.assertNotNull(criado);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.EM_REVISAO, criado.status);
        org.junit.jupiter.api.Assertions.assertEquals(professor.id.toString(), criado.autorId);
        org.junit.jupiter.api.Assertions.assertNotNull(criado.enviadoEm);
        org.junit.jupiter.api.Assertions.assertEquals("CRIADO", criado.historico.get(0).tipo);
        org.junit.jupiter.api.Assertions.assertEquals("ENVIADO", criado.historico.get(1).tipo);
        cursosTeste.add(criado);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDevePermitirQueProfessorCrieCursoPublicado() {
        given()
                .contentType("application/json")
                .body(Map.of("titulo", "Curso não publicável", "status", "PUBLICADO"))
        .when()
                .post("/cursos")
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveCriarCursoDiretamenteEmRevisaoSemAulas() {
        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Curso sem aulas",
                        "status", "EM_REVISAO"))
        .when()
                .post("/cursos")
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveSalvarRascunhoSemAulas() {
        String titulo = "Rascunho incompleto " + new ObjectId();
        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", titulo,
                        "status", "RASCUNHO"))
        .when()
                .post("/cursos")
        .then()
                .statusCode(201)
                .body("status", equalTo("RASCUNHO"));

        cursosTeste.add(cursoRepository.find("titulo", titulo).firstResult());
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveListarSomenteCursosPendentes() {
        Curso aprovado = criarCurso("Curso aprovado BE-10", StatusCurso.PUBLICADO);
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
    void deveAprovarCursoSemCorpoEAtualizarRespostaEDocumento() {
        given()
        .when()
                .post("/cursos/{courseId}/aprovar", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(cursoPendente.id.toString()))
                .body("status", equalTo("PUBLICADO"));

        Curso atualizado = cursoRepository.findById(cursoPendente.id);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.PUBLICADO, atualizado.status);
        org.junit.jupiter.api.Assertions.assertEquals("APROVADO", atualizado.historico.get(1).tipo);
        org.junit.jupiter.api.Assertions.assertNotNull(atualizado.historico.get(1).em);

        given()
        .when()
                .get("/cursos/{id}", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("PUBLICADO"))
                .body("historico[2].tipo", equalTo("APROVADO"))
                .body("historico[2].em", not(nullValue()));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveAprovarCursoMesmoComCorpoJsonNaoUtilizado() {
        Curso cursoParaAprovar = criarCurso("Curso para aprovar com JSON", StatusCurso.EM_REVISAO);

        given()
                .contentType("application/json")
                .body(Map.of("campoArbitrario", "valor"))
        .when()
                .post("/cursos/{courseId}/aprovar", cursoParaAprovar.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("PUBLICADO"));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveRejeitarCursoEAtualizarRespostaEDocumento() {
        given()
                .contentType("application/json")
                .body(Map.of("motivo", "O conteúdo precisa de mais detalhes."))
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("REJEITADO"));

        Curso atualizado = cursoRepository.findById(cursoPendente.id);
        org.junit.jupiter.api.Assertions.assertEquals(StatusCurso.REJEITADO, atualizado.status);
        org.junit.jupiter.api.Assertions.assertEquals("O conteúdo precisa de mais detalhes.", atualizado.motivoRejeicao);
        org.junit.jupiter.api.Assertions.assertEquals("REJEITADO", atualizado.historico.get(1).tipo);
        org.junit.jupiter.api.Assertions.assertNotNull(atualizado.historico.get(1).em);

        given()
        .when()
                .get("/cursos/{id}", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("REJEITADO"))
                .body("historico[2].tipo", equalTo("REJEITADO"))
                .body("historico[2].motivo", equalTo("O conteúdo precisa de mais detalhes."))
                .body("historico[2].em", not(nullValue()));

        given()
        .when()
                .get("/admin/cursos?status=REJEITADO")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.dataDecisao".formatted(cursoPendente.id), not(nullValue()))
                .body("find { it.id == '%s' }.decisaoPor".formatted(cursoPendente.id), equalTo("Curadoria"))
                .body("find { it.id == '%s' }.motivoRejeicao".formatted(cursoPendente.id), equalTo("O conteúdo precisa de mais detalhes."));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void rejeitarSemMotivoRetorna400() {
        given()
                .contentType("application/json")
                .body(Map.of())
        .when()
                .post("/cursos/{courseId}/rejeitar", cursoPendente.id.toString())
        .then()
                .statusCode(400);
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
                .contentType("application/json")
                .body(Map.of("motivo", "Motivo de rejeição para testar autorização."))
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
                .contentType("application/json")
                .body(Map.of("motivo", "Motivo de rejeição para testar autenticação."))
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
                .contentType("application/json")
                .body(Map.of("motivo", "Motivo de rejeição para curso inexistente."))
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
                .contentType("application/json")
                .body(Map.of("motivo", "Motivo de rejeição para id inválido."))
        .when()
                .post("/cursos/{courseId}/rejeitar", "id-invalido")
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void endpointsQueRetornamCursoIncluemStatus() {
        Curso cursoPublico = criarCurso("Curso aprovado para DTO", StatusCurso.PUBLICADO);
        Curso cursoParaRejeitar = criarCurso("Curso pendente para rejeição", StatusCurso.EM_REVISAO);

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
                .contentType("application/json")
                .body(Map.of("motivo", "O conteúdo precisa de mais detalhes."))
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
                .body("find { it.id == '%s' }.status".formatted(cursoPublico.id), equalTo("PUBLICADO"));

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
        Curso aprovado = criarCurso("Curso já aprovado", StatusCurso.PUBLICADO);

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", aprovado.id.toString())
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body(Map.of("motivo", "O curso precisa de uma revisão completa."))
        .when()
                .post("/cursos/{courseId}/rejeitar", aprovado.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveListarFilaNoFormatoEsperadoPeloPainelAdmin() {
        given()
        .when()
                .get("/admin/cursos?status=EM_REVISAO")
        .then()
                .statusCode(200)
                .body("id", hasItem(cursoPendente.id.toString()))
                .body("find { it.id == '%s' }.titulo".formatted(cursoPendente.id), equalTo(cursoPendente.titulo))
                .body("find { it.id == '%s' }.instrutor".formatted(cursoPendente.id), equalTo(professor.nome))
                .body("find { it.id == '%s' }.dataSubmissao".formatted(cursoPendente.id), not(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveListarCursosDoProfessorEmTodosOsStatus() {
        Curso rascunho = criarCurso("Rascunho do professor", StatusCurso.RASCUNHO);
        Curso publicado = criarCurso("Publicado do professor", StatusCurso.PUBLICADO);
        Curso rejeitado = criarCurso("Rejeitado do professor", StatusCurso.REJEITADO);

        given()
        .when()
                .get("/instrutores/me/cursos")
        .then()
                .statusCode(200)
                .body("id", hasItem(cursoPendente.id.toString()))
                .body("id", hasItem(rascunho.id.toString()))
                .body("id", hasItem(publicado.id.toString()))
                .body("id", hasItem(rejeitado.id.toString()))
                .body("find { it.id == '%s' }.status".formatted(cursoPendente.id), equalTo("EM_REVISAO"))
                .body("find { it.id == '%s' }.status".formatted(rejeitado.id), equalTo("REJEITADO"))
                .body("find { it.id == '%s' }.alunosInscritos".formatted(cursoPendente.id), equalTo(0));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void devePreservarTodoHistoricoAoReenviarUmaVersaoRejeitada() {
        cursoPendente.status = StatusCurso.REJEITADO;
        cursoPendente.motivoRejeicao = "Ajustar conteúdo.";
        cursoPendente.registrarEvento("REJEITADO", java.time.Instant.now(), "Curadoria", cursoPendente.motivoRejeicao);
        cursoRepository.update(cursoPendente);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", cursoPendente.titulo + " v2",
                        "descricao", "Versão revisada",
                        "categoria", "Tecnologia",
                        "status", "EM_REVISAO",
                        "aulas", List.of(aulaComVideo())))
        .when()
                .put("/cursos/{id}", cursoPendente.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"))
                .body("historico", org.hamcrest.Matchers.hasSize(4))
                .body("historico[0].tipo", equalTo("CRIADO"))
                .body("historico[1].tipo", equalTo("ENVIADO"))
                .body("historico[2].tipo", equalTo("REJEITADO"))
                .body("historico[3].tipo", equalTo("ENVIADO"));

        Curso atualizado = cursoRepository.findById(cursoPendente.id);
        org.junit.jupiter.api.Assertions.assertEquals(3, atualizado.historico.size());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarRascunhoSemAulasParaRevisao() {
        Curso rascunho = criarCurso("Rascunho sem aulas", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO"))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);

        org.junit.jupiter.api.Assertions.assertEquals(
                StatusCurso.RASCUNHO,
                cursoRepository.findById(rascunho.id).status);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarRascunhoComAulaSemVideoParaRevisao() {
        Curso rascunho = criarCurso("Rascunho com aula de texto", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula somente de texto",
                                "tipo", "TEXTO"))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);

        org.junit.jupiter.api.Assertions.assertEquals(
                StatusCurso.RASCUNHO,
                cursoRepository.findById(rascunho.id).status);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarRascunhoComAulaSemConteudoParaRevisao() {
        Curso rascunho = criarCurso("Rascunho com aula vazia", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of("titulo", "Aula sem conteúdo"))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);

        org.junit.jupiter.api.Assertions.assertEquals(
                StatusCurso.RASCUNHO,
                cursoRepository.findById(rascunho.id).status);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveEnviarRascunhoComAulaDeVideoParaRevisao() {
        Curso rascunho = criarCurso("Rascunho com vídeo", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(aulaComVideo())))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"))
                .body("enviadoEm", not(nullValue()));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarAulaDeVideoSemUrlParaRevisao() {
        Curso rascunho = criarCurso("Rascunho com vídeo sem URL", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula sem link",
                                "tipo", "VIDEO"))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarAulaComUrlDeVideoForaDeHttpOuHttps() {
        Curso rascunho = criarCurso("Rascunho com URL inválida", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula com URL inválida",
                                "tipo", "VIDEO",
                                "videoUrl", "file:///aula.mp4"))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveEnviarAulaDeTextoComVideoEmConteudo() {
        Curso rascunho = criarCurso("Rascunho com vídeo em conteúdo", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula de texto",
                                "tipo", "TEXTO",
                                "conteudos", List.of(Map.of(
                                        "titulo", "Vídeo da aula",
                                        "tipo", "VIDEO",
                                        "ordem", 1,
                                        "urlMaterial", "https://cdn.example.com/aula.mp4"))))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"));

        Curso atualizado = cursoRepository.findById(rascunho.id);
        org.junit.jupiter.api.Assertions.assertEquals(Conteudo.Tipo.VIDEO, atualizado.aulas.get(0).conteudos.get(0).tipo);
        org.junit.jupiter.api.Assertions.assertEquals(
                "https://cdn.example.com/aula.mp4",
                atualizado.aulas.get(0).conteudos.get(0).urlMaterial);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarAulaComConteudoVideoSemUrl() {
        Curso rascunho = criarCurso("Rascunho com conteúdo sem URL", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula de texto",
                                "tipo", "TEXTO",
                                "conteudos", List.of(Map.of(
                                        "titulo", "Vídeo sem link",
                                        "tipo", "VIDEO",
                                        "ordem", 1))))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveRemapearIdTemporarioDoMaterialVideoVinculadoAAula() {
        Curso rascunho = criarCurso("Rascunho com material de vídeo", StatusCurso.RASCUNHO);
        String idTemporario = "aula-temporaria";

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "id", idTemporario,
                                "titulo", "Aula de texto",
                                "tipo", "TEXTO")),
                        "materiais", List.of(Map.of(
                                "nome", "Vídeo complementar",
                                "tipo", "VIDEO",
                                "url", "https://cdn.example.com/aula.mp4",
                                "aulaId", idTemporario))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"));

        Curso atualizado = cursoRepository.findById(rascunho.id);
        org.junit.jupiter.api.Assertions.assertEquals(
                atualizado.aulas.get(0).id.toString(),
                atualizado.materiais.get(0).aulaId);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void naoDeveEnviarAulaComVideoMaterialDoCursoTodo() {
        Curso rascunho = criarCurso("Rascunho com vídeo geral", StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO",
                        "aulas", List.of(Map.of(
                                "titulo", "Aula de texto",
                                "tipo", "TEXTO")),
                        "materiais", List.of(Map.of(
                                "nome", "Vídeo do curso",
                                "tipo", "VIDEO",
                                "url", "https://cdn.example.com/aula.mp4"))))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void deveEnviarRascunhoComConteudoVideoJaSalvoNaAula() {
        Curso rascunho = criarCurso("Rascunho com conteúdo já salvo", StatusCurso.RASCUNHO);
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = "Aula já salva";
        aula.ordem = 1;
        Conteudo video = new Conteudo();
        video.id = new ObjectId();
        video.titulo = "Vídeo já salvo";
        video.tipo = Conteudo.Tipo.VIDEO;
        video.ordem = 1;
        video.urlMaterial = "https://cdn.example.com/video-ja-salvo.mp4";
        aula.conteudos.add(video);
        rascunho.aulas.add(aula);
        cursoRepository.update(rascunho);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", rascunho.titulo,
                        "status", "EM_REVISAO"))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"))
                .body("enviadoEm", not(nullValue()));
    }

    @Test
    @TestSecurity(user = "admin-teste", roles = "ADMIN")
    void deveLerStatusLegadosNaFilaEEmitirStatusAngular() {
        Curso legadoDraft = criarCurso("Curso legado DRAFT", StatusCurso.DRAFT);
        Curso legadoPending = criarCurso("Curso legado PENDENTE", StatusCurso.PENDENTE);
        Curso legadoPublished = criarCurso("Curso legado PUBLISHED", StatusCurso.PUBLISHED);
        Curso legadoApproved = criarCurso("Curso legado APROVADO", StatusCurso.APROVADO);

        given()
        .when()
                .get("/admin/cursos?status=EM_REVISAO")
        .then()
                .statusCode(200)
                .body("id", hasItem(cursoPendente.id.toString()))
                .body("id", hasItem(legadoPending.id.toString()))
                .body("id", not(hasItem(legadoDraft.id.toString())))
                .body("id", not(hasItem(legadoPublished.id.toString())))
                .body("id", not(hasItem(legadoApproved.id.toString())));

        given()
        .when()
                .get("/cursos")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.status".formatted(legadoPublished.id), equalTo("PUBLICADO"))
                .body("find { it.id == '%s' }.status".formatted(legadoApproved.id), equalTo("PUBLICADO"));
    }

    private Curso criarCurso(String titulo, StatusCurso status) {
        Curso curso = new Curso();
        curso.titulo = titulo + " " + new ObjectId();
        curso.status = status;
        curso.autorId = professor.id.toString();
        if (status == StatusCurso.EM_REVISAO) {
            curso.enviadoEm = java.time.Instant.now();
            curso.registrarEvento("ENVIADO", curso.enviadoEm, professor.nome, null);
        }
        cursoRepository.persist(curso);
        cursosTeste.add(curso);
        return curso;
    }

    private Map<String, Object> aulaComVideo() {
        return Map.of(
                "titulo", "Aula com vídeo",
                "tipo", "VIDEO",
                "videoUrl", "https://videos.example.com/aula.mp4",
                "duracaoMin", 10);
    }

    private void removerProfessorAnterior() {
        Usuario anterior = Usuario.find("email", PROFESSOR_EMAIL).firstResult();
        if (anterior != null) {
            anterior.delete();
        }
    }
}
