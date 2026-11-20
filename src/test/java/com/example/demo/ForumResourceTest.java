package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import com.example.demo.model.Curso;
import com.example.demo.model.ForumTopico;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.ForumTopicoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ForumResourceTest {

    private static final String ALUNO_EMAIL = "aluno.forum@teste.com";
    private static final String PROFESSOR_EMAIL = "professor.forum@teste.com";
    private static final String ADMIN_EMAIL = "admin.forum@teste.com";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    ForumTopicoRepository forumTopicoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    private Curso curso;
    private Usuario aluno;
    private Usuario professor;

    @BeforeEach
    void setUp() {
        removerUsuarioAnterior(ALUNO_EMAIL);
        removerUsuarioAnterior(PROFESSOR_EMAIL);
        removerUsuarioAnterior(ADMIN_EMAIL);

        aluno = criarUsuario(ALUNO_EMAIL, "Aluna Fórum", Perfil.ALUNO);
        professor = criarUsuario(PROFESSOR_EMAIL, "Professor Fórum", Perfil.PROFESSOR);
        criarUsuario(ADMIN_EMAIL, "Admin Fórum", Perfil.ADMIN);

        curso = new Curso();
        curso.titulo = "Curso do Fórum " + new ObjectId();
        curso.autorId = professor.id.toString();
        curso.status = StatusCurso.APROVADO;
        cursoRepository.persist(curso);
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            forumTopicoRepository.delete("cursoId", curso.id.toString());
            inscricaoRepository.delete("cursoId", curso.id.toString());
            cursoRepository.deleteById(curso.id);
        }
        removerUsuarioAnterior(ALUNO_EMAIL);
        removerUsuarioAnterior(PROFESSOR_EMAIL);
        removerUsuarioAnterior(ADMIN_EMAIL);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveListarDiscussoesDoCursoParaAlunoInscrito() {
        criarInscricaoDoAluno();
        ForumTopico topico = criarTopico("Dúvida inicial", "Texto de discussão de teste.");

        given()
                .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(200)
                .body("[0].id", equalTo(topico.id.toString()))
                .body("[0].cursoId", equalTo(curso.id.toString()))
                .body("[0].autorId", equalTo(aluno.id.toString()))
                .body("[0].autorNome", equalTo(aluno.nome))
                .body("[0].autorPerfil", equalTo("ALUNO"))
                .body("[0].em", notNullValue())
                .body("[0].respostas", org.hamcrest.Matchers.hasSize(0));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveCriarDiscussaoComAutorDoUsuarioAutenticado() {
        criarInscricaoDoAluno();

        String topicoId = given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Dúvida sobre a aula",
                        "texto", "Como configurar o ambiente para acompanhar a aula?"))
        .when()
                .post("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("cursoId", equalTo(curso.id.toString()))
                .body("autorId", equalTo(aluno.id.toString()))
                .body("autorNome", equalTo(aluno.nome))
                .body("autorPerfil", equalTo("ALUNO"))
                .body("em", notNullValue())
                .body("resolvido", equalTo(false))
                .body("respostas", org.hamcrest.Matchers.hasSize(0))
                .extract()
                .path("id");

        ForumTopico criado = forumTopicoRepository.findById(new ObjectId(topicoId));
        org.junit.jupiter.api.Assertions.assertNotNull(criado);
        org.junit.jupiter.api.Assertions.assertNotNull(criado.criadoEm);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveAdicionarRespostaERegistrarSeuAutorEData() {
        criarInscricaoDoAluno();
        ForumTopico topico = criarTopico("Dúvida sobre conteúdo", "Preciso de ajuda nesta etapa.");

        given()
                .contentType("application/json")
                .body(Map.of("texto", "Consulte o material complementar da aula."))
        .when()
                .post(
                        "/cursos/{courseId}/forum/topicos/{topicId}/respostas",
                        curso.id.toString(),
                        topico.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(topico.id.toString()))
                .body("respostas", org.hamcrest.Matchers.hasSize(1))
                .body("respostas[0].autorId", equalTo(aluno.id.toString()))
                .body("respostas[0].autorNome", equalTo(aluno.nome))
                .body("respostas[0].autorPerfil", equalTo("ALUNO"))
                .body("respostas[0].texto", equalTo("Consulte o material complementar da aula."))
                .body("respostas[0].em", notNullValue())
                .body("respostas[0].oficial", equalTo(false));

        ForumTopico atualizado = forumTopicoRepository.findById(topico.id);
        org.junit.jupiter.api.Assertions.assertEquals(1, atualizado.respostas.size());
        org.junit.jupiter.api.Assertions.assertNotNull(atualizado.respostas.get(0).criadoEm);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveBloquearAlunoSemInscricaoNoCurso() {
        given()
        .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(403);

        given()
                .contentType("application/json")
                .body(Map.of(
                        "titulo", "Dúvida sobre a aula",
                        "texto", "Como configurar o ambiente para acompanhar a aula?"))
        .when()
                .post("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void professorAutorDoCursoPodeAcessarForum() {
        given()
        .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(200);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveRecusarCursoQueNaoEstaAprovado() {
        curso.status = StatusCurso.PENDENTE;
        cursoRepository.update(curso);

        given()
        .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = ADMIN_EMAIL, roles = "ADMIN")
    void administradorPodeAcessarForumSemInscricao() {
        given()
        .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(200);
    }

    @Test
    void deveRetornar401SemAutenticacao() {
        given()
                .auth().none()
        .when()
                .get("/cursos/{courseId}/forum/topicos", curso.id.toString())
        .then()
                .statusCode(401);
    }

    private Usuario criarUsuario(String email, String nome, Perfil perfil) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = email;
        usuario.perfil = perfil;
        usuario.persist();
        return usuario;
    }

    private void criarInscricaoDoAluno() {
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = aluno.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricao.criadoEm = Instant.now();
        inscricao.persist();
    }

    private ForumTopico criarTopico(String titulo, String texto) {
        ForumTopico topico = new ForumTopico();
        topico.cursoId = curso.id.toString();
        topico.titulo = titulo;
        topico.texto = texto;
        topico.autorId = aluno.id.toString();
        topico.autorNome = aluno.nome;
        topico.autorPerfil = aluno.perfil;
        topico.criadoEm = Instant.now();
        topico.respostas = new ArrayList<>();
        forumTopicoRepository.persist(topico);
        return topico;
    }

    private void removerUsuarioAnterior(String email) {
        Usuario usuario = Usuario.find("email", email).firstResult();
        if (usuario != null) {
            inscricaoRepository.delete("usuarioId", usuario.id.toString());
            usuario.delete();
        }
    }
}
