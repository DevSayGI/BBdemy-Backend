package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class CursoDetalheResourceTest {

    @Inject
    CursoRepository cursoRepository;

    private Usuario autor;
    private Curso curso;
    private String token;
    private String tokenProfessor;
    private String tokenAdmin;

    @BeforeEach
    void setUp() {
        token = Jwt.issuer("bbdemy-app")
                .subject("aluno-teste")
                .groups(Set.of("ALUNO"))
                .sign();

        autor = new Usuario();
        autor.nome = "Professora Teste BE-6";
        autor.email = "professora.be6@teste.com";
        autor.perfil = Perfil.PROFESSOR;
        autor.persist();
        tokenProfessor = Jwt.issuer("bbdemy-app")
                .upn(autor.email)
                .groups(Set.of("PROFESSOR"))
                .sign();
        tokenAdmin = Jwt.issuer("bbdemy-app")
                .upn("admin.be6@teste.com")
                .groups(Set.of("ADMIN"))
                .sign();

        curso = new Curso();
        curso.titulo = "Curso de teste BE-6";
        curso.descricao = "Descrição completa do curso";
        curso.categoria = "Tecnologia";
        curso.avaliacaoMedia = 4.5;
        curso.autorId = autor.id.toString();
        curso.status = StatusCurso.APROVADO;
        curso.criadoEm = Instant.parse("2026-09-28T15:00:00Z");
        curso.enviadoEm = Instant.parse("2026-10-02T12:00:00Z");
        curso.registrarEvento("ENVIADO", curso.enviadoEm, autor.nome, null);
        curso.registrarEvento("APROVADO", Instant.parse("2026-10-03T12:00:00Z"), "Curadoria", null);

        // Aulas e conteúdos inseridos fora de ordem para conferir a ordenação.
        Aula aula2 = criarAula("Aula 2", 2);
        aula2.conteudos.add(criarConteudo("Vídeo da aula 2", Conteudo.Tipo.VIDEO, 1, 300));

        Aula aula1 = criarAula("Aula 1", 1);
        aula1.conteudos.add(criarConteudo("Vídeo da aula 1", Conteudo.Tipo.VIDEO, 2, 600));
        aula1.conteudos.add(criarConteudo("Leitura da aula 1", Conteudo.Tipo.TEXTO, 1, 120));

        curso.aulas = new ArrayList<>(List.of(aula2, aula1));
        cursoRepository.persist(curso);
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            cursoRepository.deleteById(curso.id);
        }
        if (autor != null && autor.id != null) {
            autor.delete();
        }
    }

    @Test
    void deveRetornarDetalhesDeCursoPublicado() {
        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(curso.id.toString()))
                .body("titulo", equalTo("Curso de teste BE-6"))
                .body("enviadoEm", nullValue())
                .body("descricao", equalTo("Descrição completa do curso"))
                .body("categoria", equalTo("Tecnologia"))
                .body("status", equalTo("PUBLICADO"))
                .body("historico", hasSize(0))
                .body("autor.nome", equalTo("Professora Teste BE-6"))
                .body("instrutor", equalTo("Professora Teste BE-6"))
                .body("autorId", equalTo(autor.id.toString()))
                .body("totalAulas", equalTo(2))
                .body("totalConteudos", equalTo(3))
                .body("duracaoTotalSegundos", equalTo(1020))
                .body("aulas", hasSize(2))
                .body("aulas[0].titulo", equalTo("Aula 1"))
                .body("aulas[0].duracaoSegundos", equalTo(720))
                .body("aulas[0].duracaoMin", equalTo(12))
                .body("aulas[0].tipo", equalTo("VIDEO"))
                .body("aulas[0].videoUrl", equalTo(curso.aulas.get(1).conteudos.get(0).urlMaterial))
                .body("aulas[1].titulo", equalTo("Aula 2"))
                .body("aulas[0].conteudos", hasSize(2))
                .body("aulas[0].conteudos[0].titulo", equalTo("Leitura da aula 1"))
                .body("aulas[0].conteudos[1].titulo", equalTo("Vídeo da aula 1"))
                .body("aulas[0].conteudos[0]", not(hasKey("urlMaterial")))
                .body("aulas[0].conteudos[0]", not(hasKey("embedding")));
    }

    @Test
    void deveRetornarListaVaziaQuandoCursoNaoTemAulas() {
        curso.aulas = new ArrayList<>();
        cursoRepository.update(curso);

        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("totalAulas", equalTo(0))
                .body("duracaoTotalSegundos", equalTo(0))
                .body("aulas", hasSize(0));
    }

    @Test
    void deveRetornarAulaDeTextoSemVideoEArredondarDuracaoParaCima() {
        Aula aula = criarAula("Aula só de texto", 1);
        aula.conteudos.add(criarConteudo("Leitura", Conteudo.Tipo.TEXTO, 1, 90));
        curso.aulas = new ArrayList<>(List.of(aula));
        cursoRepository.update(curso);

        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulas[0].tipo", equalTo("TEXTO"))
                .body("aulas[0].videoUrl", nullValue())
                .body("aulas[0].duracaoMin", equalTo(2));
    }

    @Test
    void deveRetornarDuracaoMinNulaQuandoAulaNaoTemDuracao() {
        Aula aula = criarAula("Aula sem duração", 1);
        aula.conteudos.add(criarConteudo("Vídeo", Conteudo.Tipo.VIDEO, 1, 0));
        curso.aulas = new ArrayList<>(List.of(aula));
        cursoRepository.update(curso);

        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulas[0].duracaoMin", nullValue());
    }

    @Test
    void deveRetornar401SemToken() {
        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(401);
    }

    @Test
    void deveRetornarAutorNuloQuandoAutorNaoExiste() {
        curso.autorId = new ObjectId().toString();
        cursoRepository.update(curso);

        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("autor", nullValue())
                .body("instrutor", nullValue());
    }

    @Test
    void deveRetornar404QuandoCursoNaoEstaPublicado() {
        curso.status = StatusCurso.EM_REVISAO;
        cursoRepository.update(curso);

        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(404);
    }

    @Test
    void professorAutorPodeConsultarCursoEmRevisao() {
        curso.status = StatusCurso.EM_REVISAO;
        cursoRepository.update(curso);

        given()
                .auth().oauth2(tokenProfessor)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("EM_REVISAO"))
                .body("enviadoEm", equalTo("2026-10-02T12:00:00Z"))
                .body("historico", hasSize(3))
                .body("historico[0].tipo", equalTo("CRIADO"))
                .body("historico[1].tipo", equalTo("ENVIADO"))
                .body("historico[2].tipo", equalTo("APROVADO"));
    }

    @Test
    void deveIncluirCriacaoEEnvioQuandoHistoricoLegadoEstaVazio() {
        curso.status = StatusCurso.EM_REVISAO;
        curso.historico.clear();
        cursoRepository.update(curso);

        given()
                .auth().oauth2(tokenProfessor)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("historico", hasSize(2))
                .body("historico[0].tipo", equalTo("CRIADO"))
                .body("historico[1].tipo", equalTo("ENVIADO"))
                .body("historico[1].em", equalTo("2026-10-02T12:00:00Z"));
    }

    @Test
    void administradorPodeConsultarRascunho() {
        curso.status = StatusCurso.RASCUNHO;
        cursoRepository.update(curso);

        given()
                .auth().oauth2(tokenAdmin)
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("RASCUNHO"));
    }

    @Test
    void deveRetornar404QuandoCursoNaoExiste() {
        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    void deveRetornar400QuandoIdEInvalido() {
        given()
                .auth().oauth2(token)
        .when()
                .get("/cursos/{id}", "id-invalido")
        .then()
                .statusCode(400);
    }

    private Aula criarAula(String titulo, int ordem) {
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = titulo;
        aula.ordem = ordem;
        aula.dataCriacao = Instant.now();
        return aula;
    }

    private Conteudo criarConteudo(String titulo, Conteudo.Tipo tipo, int ordem, int duracaoSegundos) {
        Conteudo conteudo = new Conteudo();
        conteudo.id = new ObjectId();
        conteudo.titulo = titulo;
        conteudo.tipo = tipo;
        conteudo.ordem = ordem;
        conteudo.urlMaterial = "https://cdn.example.com/" + conteudo.id + ".mp4";
        conteudo.duracaoSegundos = duracaoSegundos;
        conteudo.dataCriacao = Instant.now();
        return conteudo;
    }
}
