package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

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
class SimilaridadeResourceTest {

    private static final String PROFESSOR_EMAIL = "professor.similaridade@teste.com";

    @Inject
    CursoRepository cursoRepository;

    private final List<Curso> cursosTeste = new ArrayList<>();
    private Usuario professor;

    @BeforeEach
    void setUp() {
        Usuario anterior = Usuario.find("email", PROFESSOR_EMAIL).firstResult();
        if (anterior != null) {
            anterior.delete();
        }
        professor = new Usuario();
        professor.nome = "Professor Similaridade";
        professor.email = PROFESSOR_EMAIL;
        professor.perfil = Perfil.PROFESSOR;
        professor.persist();
    }

    @AfterEach
    void tearDown() {
        cursosTeste.stream()
                .filter(curso -> curso.id != null)
                .forEach(curso -> cursoRepository.deleteById(curso.id));
        cursosTeste.clear();
        if (professor != null && professor.id != null) {
            professor.delete();
        }
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void detectaSemelhancaPorTituloDescricaoECategoriaNormalizados() {
        Curso existente = criarCurso(
                "Introdução à Análise de Dados",
                "Curso introdutório para análise de dados com Python.",
                "Dados",
                StatusCurso.PUBLISHED);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "INTRODUCAO - analise de dados",
                        "descricao", "Curso introdutorio para analise de dados com Python",
                        "categoria", "DÁDOS"))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("id", hasItem(existente.id.toString()))
                .body("find { it.id == '%s' }.titulo".formatted(existente.id), equalTo(existente.titulo))
                .body("find { it.id == '%s' }.categoria".formatted(existente.id), equalTo(existente.categoria))
                .body("find { it.id == '%s' }.status".formatted(existente.id), equalTo("PUBLICADO"))
                .body("find { it.id == '%s' }.autorId".formatted(existente.id), equalTo(professor.id.toString()))
                .body("find { it.id == '%s' }.instrutor".formatted(existente.id), equalTo(professor.nome))
                .body("find { it.id == '%s' }.similaridade".formatted(existente.id), greaterThan(0.30f))
                .body("find { it.id == '%s' }.criteriosEmComum".formatted(existente.id), hasItem("TITULO"))
                .body("find { it.id == '%s' }.criteriosEmComum".formatted(existente.id), hasItem("DESCRICAO"))
                .body("find { it.id == '%s' }.criteriosEmComum".formatted(existente.id), hasItem("ASSUNTO"));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void detectaTitulosParecidosSemDescricaoOuCategoriaCoincidentes() {
        Curso existente = criarCursoExato(
                "Introdução à Programação com Python",
                "Aprenda estruturas de dados.",
                "Tecnologia",
                StatusCurso.PUBLICADO);

        given()
                .contentType("application/json")
                .body("{\"titulo\":\"Introdução ao Python\",\"descricao\":\"\",\"categoria\":\"\"}")
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("id", hasItem(existente.id.toString()))
                .body("find { it.id == '%s' }.similaridade".formatted(existente.id), greaterThan(0.30f))
                .body("find { it.id == '%s' }.criteriosEmComum".formatted(existente.id), hasItem("TITULO"));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void camposNulosOuVaziosRetornamListaVazia() {
        given()
                .contentType("application/json")
                .body("{\"cursoId\":null,\"titulo\":null,\"descricao\":null,\"categoria\":null}")
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("", org.hamcrest.Matchers.empty());

        given()
                .contentType("application/json")
                .body("{\"cursoId\":\"\",\"titulo\":\"  \",\"descricao\":\"\",\"categoria\":\" \"}")
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("", org.hamcrest.Matchers.empty());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void criarCursoSemelhanteNaoBloqueiaEIncluiCursosSemelhantesNaResposta() {
        Curso existente = criarCurso(
                "Fundamentos de Segurança de Dados",
                "Práticas para proteger dados corporativos.",
                "Segurança",
                StatusCurso.PUBLICADO);

        var resposta = given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Fundamentos de Segurança de Dados",
                        "descricao", "Práticas para proteger dados corporativos.",
                        "categoria", "Segurança",
                        "status", "RASCUNHO"))
        .when()
                .post("/cursos")
        .then()
                .statusCode(201)
                .body("status", equalTo("RASCUNHO"))
                .body("cursosSemelhantes", notNullValue())
        .body("cursosSemelhantes[0].id", equalTo(existente.id.toString()));
        String cursoId = resposta.extract().path("id");
        cursosTeste.add(cursoRepository.findById(new ObjectId(cursoId)));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void editarCursoSemelhanteNaoBloqueiaEIncluiCursosSemelhantesNaResposta() {
        Curso existente = criarCurso(
                "Java para serviços corporativos",
                "Desenvolvimento de serviços backend em Java.",
                "Tecnologia",
                StatusCurso.PUBLICADO);
        Curso rascunho = criarCurso(
                "Rascunho inicial",
                "Descrição inicial.",
                "Gestão",
                StatusCurso.RASCUNHO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Java para serviços corporativos",
                        "descricao", "Desenvolvimento de serviços backend em Java.",
                        "categoria", "Tecnologia",
                        "status", "RASCUNHO"))
        .when()
                .put("/cursos/{id}", rascunho.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("RASCUNHO"))
                .body("cursosSemelhantes.id", not(hasItem(rascunho.id.toString())))
                .body("cursosSemelhantes[0].id", equalTo(existente.id.toString()));
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void detalhesDoCursoContinuamCompatíveis() {
        Curso curso = criarCurso(
                "Curso para detalhes",
                "Descrição dos detalhes.",
                "Tecnologia",
                StatusCurso.RASCUNHO);

        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(curso.id.toString()))
                .body("cursosSemelhantes", notNullValue())
                .body("cursosSemelhantes", org.hamcrest.Matchers.empty());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void verificacaoPreviaIgnoraCursoIdInformado() {
        Curso proprio = criarCurso(
                "Introdução a compliance",
                "Regras de conformidade corporativa.",
                "Compliance",
                StatusCurso.PUBLICADO);
        Curso outro = criarCurso(
                "Introdução a compliance",
                "Regras de conformidade corporativa.",
                "Compliance",
                StatusCurso.EM_REVISAO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "cursoId", proprio.id.toString(),
                        "titulo", proprio.titulo,
                        "descricao", proprio.descricao,
                        "categoria", proprio.categoria))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("id", not(hasItem(proprio.id.toString())))
                .body("id", hasItem(outro.id.toString()));
    }

    @Test
    @TestSecurity(user = "aluno.similaridade@teste.com", roles = "ALUNO")
    void verificacaoPreviaBloqueiaAluno() {
        given()
                .contentType("application/json")
                .body(Map.of("titulo", "Curso de tecnologia"))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(403);
    }

    @Test
    void verificacaoPreviaExigeAutenticacao() {
        given()
                .contentType("application/json")
                .body(Map.of("titulo", "Curso de tecnologia"))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(401);
    }

    @Test
    @TestSecurity(user = "admin-similaridade@teste.com", roles = "ADMIN")
    void curadoriaListaSemelhantesEIgnoraOProprioCurso() {
        Curso avaliado = criarCurso(
                "Gestão de riscos operacionais",
                "Identificação e mitigação de riscos.",
                "Gestão",
                StatusCurso.EM_REVISAO);
        Curso concorrente = criarCurso(
                "Gestão de riscos operacionais",
                "Identificação e mitigação de riscos.",
                "Gestão",
                StatusCurso.PUBLICADO);
        Curso rascunho = criarCurso(
                "Gestão de riscos operacionais",
                "Identificação e mitigação de riscos.",
                "Gestão",
                StatusCurso.RASCUNHO);
        Curso rejeitado = criarCurso(
                "Gestão de riscos operacionais",
                "Identificação e mitigação de riscos.",
                "Gestão",
                StatusCurso.REJEITADO);

        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", avaliado.id.toString())
        .then()
                .statusCode(200)
                .body("id", not(hasItem(avaliado.id.toString())))
                .body("id", hasItem(concorrente.id.toString()))
                .body("id", not(hasItem(rascunho.id.toString())))
                .body("id", not(hasItem(rejeitado.id.toString())));
    }

    @Test
    @TestSecurity(user = "admin-similaridade@teste.com", roles = "ADMIN")
    void adminVeSemelhantesNasListagensEDetalhesAntesDaDecisao() {
        Curso emRevisao = criarCursoExato(
                "Introdução à segurança de dados",
                "Proteção de dados corporativos.",
                "Segurança",
                StatusCurso.EM_REVISAO);
        Curso publicado = criarCursoExato(
                "Introdução a segurança de dados",
                "Proteção dos dados corporativos.",
                "Segurança",
                StatusCurso.PUBLICADO);
        Curso paraRejeitar = criarCursoExato(
                "Curso de atendimento ao cliente",
                "Boas práticas de atendimento.",
                "Atendimento",
                StatusCurso.EM_REVISAO);

        given()
        .when()
                .get("/admin/cursos?status=EM_REVISAO")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.cursosSemelhantes[0].id".formatted(emRevisao.id),
                        equalTo(publicado.id.toString()))
                .body("find { it.id == '%s' }.cursosSemelhantes.id".formatted(emRevisao.id),
                        not(hasItem(emRevisao.id.toString())));

        given()
        .when()
                .get("/cursos/pendentes")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.cursosSemelhantes[0].id".formatted(emRevisao.id),
                        equalTo(publicado.id.toString()))
                .body("find { it.id == '%s' }.cursosSemelhantes.id".formatted(emRevisao.id),
                        not(hasItem(emRevisao.id.toString())));

        given()
        .when()
                .get("/cursos/{id}", emRevisao.id.toString())
        .then()
                .statusCode(200)
                .body("cursosSemelhantes[0].id", equalTo(publicado.id.toString()))
                .body("cursosSemelhantes.id", not(hasItem(emRevisao.id.toString())));

        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", emRevisao.id.toString())
        .then()
                .statusCode(200)
                .body("id", hasItem(publicado.id.toString()))
                .body("id", not(hasItem(emRevisao.id.toString())));

        given()
        .when()
                .post("/cursos/{courseId}/aprovar", emRevisao.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("PUBLICADO"));

        given()
                .contentType("application/json")
                .body(Map.of("motivo", "Conteúdo precisa de ajustes."))
        .when()
                .post("/cursos/{courseId}/rejeitar", paraRejeitar.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("REJEITADO"));

        given()
        .when()
                .get("/cursos/{id}", publicado.id.toString())
        .then()
                .statusCode(200)
                .body("cursosSemelhantes", org.hamcrest.Matchers.empty());
    }

    @Test
    void catalogoPublicoMantemSemelhantesVazio() {
        Curso publicado = criarCursoExato(
                "Curso publicado no catálogo",
                "Descrição de catálogo.",
                "Tecnologia",
                StatusCurso.PUBLICADO);

        given()
        .when()
                .get("/cursos")
        .then()
                .statusCode(200)
                .body("find { it.id == '%s' }.cursosSemelhantes".formatted(publicado.id),
                        org.hamcrest.Matchers.empty());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void curadoriaDeSemelhantesBloqueiaProfessor() {
        Curso curso = criarCurso(
                "Curso em revisão",
                "Descrição para curadoria.",
                "Gestão",
                StatusCurso.EM_REVISAO);

        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", curso.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    @TestSecurity(user = "aluno.similaridade@teste.com", roles = "ALUNO")
    void curadoriaDeSemelhantesBloqueiaAluno() {
        Curso curso = criarCurso(
                "Curso em revisão",
                "Descrição para curadoria.",
                "Gestão",
                StatusCurso.EM_REVISAO);

        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", curso.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    void curadoriaDeSemelhantesExigeAutenticacao() {
        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", new ObjectId().toString())
        .then()
                .statusCode(401);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void cursosTotalmenteDiferentesRetornamListaVazia() {
        criarCurso(
                "Culinária regional brasileira",
                "Receitas tradicionais e técnicas de preparo.",
                "Gastronomia",
                StatusCurso.PUBLICADO);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Programação de sistemas distribuídos",
                        "descricao", "Arquitetura de software e processamento concorrente.",
                        "categoria", "Tecnologia"))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("", org.hamcrest.Matchers.empty());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void limitaListaDeSemelhantesACincoResultados() {
        for (int i = 0; i < 6; i++) {
            criarCurso(
                    "Fundamentos de análise de dados",
                    "Aprenda análise de dados e relatórios.",
                    "Dados",
                    StatusCurso.PUBLICADO);
        }

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Fundamentos de análise de dados",
                        "descricao", "Aprenda análise de dados e relatórios.",
                        "categoria", "Dados"))
        .when()
                .post("/cursos/semelhantes")
        .then()
                .statusCode(200)
                .body("size()", equalTo(5));
    }

    @Test
    @TestSecurity(user = "admin-similaridade@teste.com", roles = "ADMIN")
    void cursoInexistenteNaCuradoriaRetorna404() {
        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = "admin-similaridade@teste.com", roles = "ADMIN")
    void idInvalidoNaCuradoriaRetorna400() {
        given()
        .when()
                .get("/cursos/{courseId}/semelhantes", "id-invalido")
        .then()
                .statusCode(400);
    }

    private Curso criarCurso(String titulo, String descricao, String categoria, StatusCurso status) {
        return criarCursoExato(titulo + " " + new ObjectId(), descricao, categoria, status);
    }

    private Curso criarCursoExato(String titulo, String descricao, String categoria, StatusCurso status) {
        Curso curso = new Curso();
        curso.titulo = titulo;
        curso.descricao = descricao;
        curso.categoria = categoria;
        curso.status = status;
        curso.autorId = professor.id.toString();
        cursoRepository.persist(curso);
        cursosTeste.add(curso);
        return curso;
    }
}
