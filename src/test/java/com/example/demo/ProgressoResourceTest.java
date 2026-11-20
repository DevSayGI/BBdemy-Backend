package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import com.example.demo.model.Aula;
import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import com.example.demo.repository.ProgressoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Testes do BE-12, seguindo os casos CT06 a CT09 (Casos_de_Teste.md).
@QuarkusTest
class ProgressoResourceTest {

    private static final String ALUNO_EMAIL = "aluno.be12@teste.com";
    private static final String OUTRO_ALUNO_EMAIL = "outro.aluno.be12@teste.com";
    private static final String URL = "/alunos/me/cursos/{id}/progresso";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoRepository progressoRepository;

    private Curso curso;
    private Usuario aluno;
    private String aula1;
    private String aula2;
    private String aula3;

    @BeforeEach
    void setUp() {
        removerUsuarios();
        aluno = criarUsuario(ALUNO_EMAIL, "Aluna BE-12");
        criarUsuario(OUTRO_ALUNO_EMAIL, "Outro Aluno BE-12");

        curso = new Curso();
        curso.titulo = "Curso BE-12 " + new ObjectId();
        curso.autorId = new ObjectId().toString();
        curso.status = StatusCurso.PUBLICADO;
        // Inseridas fora de ordem para conferir que a "próxima aula" segue a ordem do curso.
        Aula a3 = criarAula("Aula 3", 3);
        Aula a1 = criarAula("Aula 1", 1);
        Aula a2 = criarAula("Aula 2", 2);
        curso.aulas = new ArrayList<>(List.of(a3, a1, a2));
        cursoRepository.persist(curso);
        aula1 = a1.id.toString();
        aula2 = a2.id.toString();
        aula3 = a3.id.toString();
    }

    @AfterEach
    void tearDown() {
        if (curso != null && curso.id != null) {
            inscricaoRepository.delete("cursoId", curso.id.toString());
            progressoRepository.delete("cursoId", curso.id.toString());
            cursoRepository.deleteById(curso.id);
        }
        removerUsuarios();
    }

    // CT06 - Iniciar um curso
    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void inscricaoCriaProgressoNaoIniciado() {
        given().post("/cursos/{id}/inscricoes", curso.id.toString()).then().statusCode(201);

        Progresso salvo = progressoRepository.buscar(aluno.id.toString(), curso.id.toString());
        Assertions.assertNotNull(salvo);
        Assertions.assertEquals(StatusProgresso.NAO_INICIADO, salvo.status);

        given()
        .when()
                .get(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("cursoId", equalTo(curso.id.toString()))
                .body("percentual", equalTo(0))
                .body("aulasConcluidas", hasSize(0))
                .body("totalAulas", equalTo(3))
                .body("aulasRestantes", equalTo(3))
                .body("proximaAulaId", equalTo(aula1))
                .body("proximaAulaTitulo", equalTo("Aula 1"))
                .body("ultimaAulaId", nullValue())
                .body("status", equalTo("NAO_INICIADO"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void abrirAulaSoRegistraAcesso() {
        inscrever();

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", false))
        .when()
                .put(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("percentual", equalTo(0))
                .body("aulasConcluidas", hasSize(0))
                .body("ultimaAulaId", equalTo(aula1))
                .body("atualizadoEm", notNullValue())
                .body("status", equalTo("EM_ANDAMENTO"));
    }

    // CT07 - Atualizar progresso após concluir conteúdo
    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void concluirAulaRecalculaPercentual() {
        inscrever();

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", true))
        .when()
                .put(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("percentual", equalTo(33))
                .body("aulasConcluidas", contains(aula1))
                .body("aulasRestantes", equalTo(2))
                .body("proximaAulaId", equalTo(aula2))
                .body("ultimaAulaId", equalTo(aula1))
                .body("status", equalTo("EM_ANDAMENTO"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void concluirDeNovoNaoDuplica() {
        inscrever();
        concluir(aula1);

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", true))
        .when()
                .put(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulasConcluidas", hasSize(1))
                .body("percentual", equalTo(33));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void abrirAulaJaConcluidaNaoDesfazConclusao() {
        inscrever();
        concluir(aula1);

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", false))
        .when()
                .put(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulasConcluidas", contains(aula1));
    }

    // CT08 - Interromper e posteriormente retomar curso
    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void progressoContinuaSalvoAoVoltar() {
        inscrever();
        concluir(aula1);
        abrir(aula2);

        given()
        .when()
                .get(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("percentual", equalTo(33))
                .body("aulasConcluidas", contains(aula1))
                .body("ultimaAulaId", equalTo(aula2))
                .body("proximaAulaId", equalTo(aula2));
    }

    // CT09 - Concluir curso
    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void concluirTodasAsAulasConcluiCurso() {
        inscrever();
        concluir(aula1);
        concluir(aula3);

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula2, "concluida", true))
        .when()
                .put(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("percentual", equalTo(100))
                .body("aulasRestantes", equalTo(0))
                .body("proximaAulaId", nullValue())
                .body("status", equalTo("CONCLUIDO"))
                .body("concluidoEm", notNullValue());

        Progresso salvo = progressoRepository.buscar(aluno.id.toString(), curso.id.toString());
        Assertions.assertEquals(StatusProgresso.CONCLUIDO, salvo.status);
        Assertions.assertEquals(100, salvo.percentual);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void aulaRemovidaDoCursoDeixaDeContar() {
        inscrever();
        concluir(aula1);
        concluir(aula3);
        curso.aulas.removeIf(aula -> aula.id.toString().equals(aula3));
        cursoRepository.update(curso);

        given()
        .when()
                .get(URL, curso.id.toString())
        .then()
                .statusCode(200)
                .body("totalAulas", equalTo(2))
                .body("aulasConcluidas", contains(aula1))
                .body("percentual", equalTo(50));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void inscricaoAntigaSemProgressoGanhaProgressoNaConsulta() {
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = aluno.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricao.criadoEm = Instant.now();
        inscricao.persist();

        given().get(URL, curso.id.toString()).then().statusCode(200).body("percentual", equalTo(0));
        Assertions.assertNotNull(progressoRepository.buscar(aluno.id.toString(), curso.id.toString()));
    }

    @Test
    @TestSecurity(user = OUTRO_ALUNO_EMAIL, roles = "ALUNO")
    void progressoDeUmAlunoNaoApareceParaOutro() {
        Progresso alheio = Progresso.novo(aluno.id.toString(), curso.id.toString());
        alheio.aulasConcluidas = new ArrayList<>(List.of(aula1));
        progressoRepository.persist(alheio);
        Usuario outro = Usuario.find("email", OUTRO_ALUNO_EMAIL).firstResult();
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = outro.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricao.persist();

        given().get(URL, curso.id.toString()).then().statusCode(200).body("aulasConcluidas", hasSize(0));
    }

    // ---------- Erros ----------

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void semInscricaoRetorna403() {
        given().get(URL, curso.id.toString()).then().statusCode(403);
        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(403);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void aulaQueNaoEDoCursoRetorna400() {
        inscrever();
        given()
                .contentType("application/json")
                .body(Map.of("aulaId", new ObjectId().toString(), "concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(400);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void semAulaIdRetorna400() {
        inscrever();
        given()
                .contentType("application/json")
                .body(Map.of("concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(400);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoQueSaiuDePublicadoNaoAceitaNovoProgresso() {
        inscrever();
        curso.status = StatusCurso.EM_REVISAO;
        cursoRepository.update(curso);

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(404);
        // O progresso já feito continua consultável.
        given().get(URL, curso.id.toString()).then().statusCode(200);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoInexistenteOuIdInvalido() {
        given().get(URL, new ObjectId().toString()).then().statusCode(404);
        given().get(URL, "id-invalido").then().statusCode(400);
    }

    @Test
    void semTokenRetorna401() {
        given().auth().none().get(URL, curso.id.toString()).then().statusCode(401);
        given().auth().none()
                .contentType("application/json")
                .body(Map.of("aulaId", aula1, "concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(401);
    }

    // ---------- Auxiliares ----------

    private void inscrever() {
        given().post("/cursos/{id}/inscricoes", curso.id.toString()).then().statusCode(201);
    }

    private void concluir(String aulaId) {
        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aulaId, "concluida", true))
                .put(URL, curso.id.toString())
                .then().statusCode(200);
    }

    private void abrir(String aulaId) {
        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aulaId, "concluida", false))
                .put(URL, curso.id.toString())
                .then().statusCode(200);
    }

    private Usuario criarUsuario(String email, String nome) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = email;
        usuario.perfil = Perfil.ALUNO;
        usuario.persist();
        return usuario;
    }

    private Aula criarAula(String titulo, int ordem) {
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = titulo;
        aula.ordem = ordem;
        aula.dataCriacao = Instant.now();
        return aula;
    }

    private void removerUsuarios() {
        for (String email : List.of(ALUNO_EMAIL, OUTRO_ALUNO_EMAIL)) {
            Usuario usuario = Usuario.find("email", email).firstResult();
            if (usuario != null) {
                inscricaoRepository.delete("usuarioId", usuario.id.toString());
                progressoRepository.delete("usuarioId", usuario.id.toString());
                usuario.delete();
            }
        }
    }
}
