package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Testes do BE-11: inscrição e acesso às aulas e materiais.
@QuarkusTest
class AcessoConteudoResourceTest {

    private static final String ALUNO_EMAIL = "aluno.be11@teste.com";
    private static final String PROFESSOR_EMAIL = "professor.be11@teste.com";
    private static final String OUTRO_PROFESSOR_EMAIL = "outro.professor.be11@teste.com";
    private static final String ADMIN_EMAIL = "admin.be11@teste.com";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    private Curso curso;
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        removerUsuarios();
        aluno = criarUsuario(ALUNO_EMAIL, "Aluna BE-11", Perfil.ALUNO);
        Usuario professor = criarUsuario(PROFESSOR_EMAIL, "Professor BE-11", Perfil.PROFESSOR);
        criarUsuario(OUTRO_PROFESSOR_EMAIL, "Outro Professor BE-11", Perfil.PROFESSOR);
        criarUsuario(ADMIN_EMAIL, "Admin BE-11", Perfil.ADMIN);

        curso = new Curso();
        curso.titulo = "Curso BE-11 " + new ObjectId();
        curso.autorId = professor.id.toString();
        curso.status = StatusCurso.APROVADO;

        // Aulas e conteúdos fora de ordem para conferir a ordenação da resposta.
        Aula aula2 = criarAula("Aula 2", 2);
        aula2.conteudos.add(criarConteudo("Vídeo da aula 2", Conteudo.Tipo.VIDEO, 1));
        Aula aula1 = criarAula("Aula 1", 1);
        aula1.conteudos.add(criarConteudo("Apostila da aula 1", Conteudo.Tipo.TEXTO, 2));
        aula1.conteudos.add(criarConteudo("Vídeo da aula 1", Conteudo.Tipo.VIDEO, 1));
        curso.aulas = new ArrayList<>(List.of(aula2, aula1));
        cursoRepository.persist(curso);
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            inscricaoRepository.delete("cursoId", curso.id.toString());
            cursoRepository.deleteById(curso.id);
        }
        removerUsuarios();
    }

    // ---------- Inscrição ----------

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveInscreverAlunoEmCursoAprovado() {
        given()
        .when()
                .post("/api/v1/courses/{courseId}/enroll", curso.id.toString())
        .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("usuarioId", equalTo(aluno.id.toString()))
                .body("cursoId", equalTo(curso.id.toString()))
                .body("criadoEm", notNullValue());

        Assertions.assertTrue(inscricaoRepository.existeParaUsuarioECurso(
                aluno.id.toString(), curso.id.toString()));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void inscreverDuasVezesNaoDuplicaInscricao() {
        String primeiroId = given()
                .post("/api/v1/courses/{courseId}/enroll", curso.id.toString())
                .then().statusCode(201)
                .extract().path("id");

        given()
        .when()
                .post("/api/v1/courses/{courseId}/enroll", curso.id.toString())
        .then()
                .statusCode(200)
                .body("id", equalTo(primeiroId));

        Assertions.assertEquals(1, inscricaoRepository.count(
                "usuarioId = ?1 and cursoId = ?2", aluno.id.toString(), curso.id.toString()));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void naoDeveInscreverEmCursoNaoAprovado() {
        curso.status = StatusCurso.PENDENTE;
        cursoRepository.update(curso);

        given()
        .when()
                .post("/api/v1/courses/{courseId}/enroll", curso.id.toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveRetornar404AoInscreverEmCursoInexistente() {
        given()
        .when()
                .post("/api/v1/courses/{courseId}/enroll", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveRetornar400ComIdInvalido() {
        given().post("/api/v1/courses/{courseId}/enroll", "id-invalido").then().statusCode(400);
        given().get("/api/v1/courses/{courseId}/contents", "id-invalido").then().statusCode(400);
    }

    // ---------- Acesso aos conteúdos ----------

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoInscritoRecebeAulasEMateriaisEmOrdem() {
        criarInscricaoDoAluno();

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(200)
                .body("cursoId", equalTo(curso.id.toString()))
                .body("titulo", equalTo(curso.titulo))
                .body("totalAulas", equalTo(2))
                .body("totalConteudos", equalTo(3))
                .body("aulas", hasSize(2))
                .body("aulas[0].titulo", equalTo("Aula 1"))
                .body("aulas[0].ordem", equalTo(1))
                .body("aulas[1].titulo", equalTo("Aula 2"))
                .body("aulas[0].conteudos[0].titulo", equalTo("Vídeo da aula 1"))
                .body("aulas[0].conteudos[0].tipo", equalTo("VIDEO"))
                .body("aulas[0].conteudos[0].urlMaterial", notNullValue())
                .body("aulas[0].conteudos[1].titulo", equalTo("Apostila da aula 1"))
                .body("aulas[0].conteudos[1].ordem", equalTo(2))
                .body("aulas[0].conteudos[0]", not(hasKey("embedding")));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoAcessaConteudosDepoisDeSeInscreverPelaApi() {
        given().post("/api/v1/courses/{courseId}/enroll", curso.id.toString()).then().statusCode(201);

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulas", hasSize(2));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoSemInscricaoRecebe403() {
        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoNaoVeConteudoDeCursoNaoAprovadoMesmoInscrito() {
        criarInscricaoDoAluno();
        curso.status = StatusCurso.REJEITADO;
        cursoRepository.update(curso);

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void professorAutorVeConteudoMesmoComCursoEmRevisao() {
        curso.status = StatusCurso.PENDENTE;
        cursoRepository.update(curso);

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulas", hasSize(2));
    }

    @Test
    @TestSecurity(user = OUTRO_PROFESSOR_EMAIL, roles = "PROFESSOR")
    void professorQueNaoEAutorPrecisaSeInscrever() {
        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(403);
    }

    @Test
    @TestSecurity(user = ADMIN_EMAIL, roles = "ADMIN")
    void adminVeConteudoDeCursoPendenteParaCuradoria() {
        curso.status = StatusCurso.PENDENTE;
        cursoRepository.update(curso);

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(200);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoSemAulasRetornaListaVazia() {
        criarInscricaoDoAluno();
        curso.aulas = new ArrayList<>();
        cursoRepository.update(curso);

        given()
        .when()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
        .then()
                .statusCode(200)
                .body("totalAulas", equalTo(0))
                .body("aulas", hasSize(0));
    }

    @Test
    void deveRetornar401SemAutenticacao() {
        given().auth().none()
                .post("/api/v1/courses/{courseId}/enroll", curso.id.toString())
                .then().statusCode(401);
        given().auth().none()
                .get("/api/v1/courses/{courseId}/contents", curso.id.toString())
                .then().statusCode(401);
    }

    // ---------- Auxiliares ----------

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

    private Aula criarAula(String titulo, int ordem) {
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = titulo;
        aula.ordem = ordem;
        aula.dataCriacao = Instant.now();
        return aula;
    }

    private Conteudo criarConteudo(String titulo, Conteudo.Tipo tipo, int ordem) {
        Conteudo conteudo = new Conteudo();
        conteudo.id = new ObjectId();
        conteudo.titulo = titulo;
        conteudo.tipo = tipo;
        conteudo.ordem = ordem;
        conteudo.urlMaterial = "https://cdn.example.com/" + conteudo.id;
        conteudo.duracaoSegundos = 300;
        conteudo.embedding = List.of(0.1f, 0.2f);
        conteudo.dataCriacao = Instant.now();
        return conteudo;
    }

    private void removerUsuarios() {
        for (String email : List.of(ALUNO_EMAIL, PROFESSOR_EMAIL, OUTRO_PROFESSOR_EMAIL, ADMIN_EMAIL)) {
            Usuario usuario = Usuario.find("email", email).firstResult();
            if (usuario != null) {
                inscricaoRepository.delete("usuarioId", usuario.id.toString());
                usuario.delete();
            }
        }
    }
}
