package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import com.example.demo.model.Aula;
import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.AvaliacaoRepository;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import com.example.demo.repository.ProgressoRepository;
import com.example.demo.security.JwtUtils;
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
class PontuacaoResourceTest {

    private static final String PROFESSOR_EMAIL = "professor.pontuacao@teste.com";
    private static final String ALUNO_EMAIL = "aluno.pontuacao@teste.com";
    private static final String SEGUNDO_ALUNO_EMAIL = "aluno2.pontuacao@teste.com";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoRepository progressoRepository;

    @Inject
    AvaliacaoRepository avaliacaoRepository;

    private final List<Curso> cursosTeste = new ArrayList<>();
    private final List<Usuario> usuariosTeste = new ArrayList<>();
    private Usuario professor;
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        removerUsuarioAnterior(PROFESSOR_EMAIL);
        removerUsuarioAnterior(ALUNO_EMAIL);
        removerUsuarioAnterior(SEGUNDO_ALUNO_EMAIL);
        professor = criarUsuario(PROFESSOR_EMAIL, "Professor Pontuação", Perfil.PROFESSOR);
        aluno = criarUsuario(ALUNO_EMAIL, "Aluno Pontuação", Perfil.ALUNO);
    }

    @AfterEach
    void tearDown() {
        for (Curso curso : cursosTeste) {
            if (curso.id != null) {
                String cursoId = curso.id.toString();
                avaliacaoRepository.delete("cursoId", cursoId);
                inscricaoRepository.delete("cursoId", cursoId);
                progressoRepository.delete("cursoId", cursoId);
                cursoRepository.deleteById(curso.id);
            }
        }
        cursosTeste.clear();
        usuariosTeste.stream()
                .filter(usuario -> usuario.id != null)
                .forEach(Usuario::delete);
        usuariosTeste.clear();
    }

    @Test
    void visualizacaoIncrementaContagemSemGerarPontos() {
        Curso curso = criarCurso("Curso com visualizações");
        curso.visualizacoes = null;
        curso.pontuacaoTotal = 25;
        cursoRepository.update(curso);

        given()
        .when()
                .post("/cursos/{courseId}/visualizacoes", curso.id.toString())
        .then()
                .statusCode(200)
                .body("cursoId", equalTo(curso.id.toString()))
                .body("visualizacoes", equalTo(1));

        Curso atualizado = cursoRepository.findById(curso.id);
        org.junit.jupiter.api.Assertions.assertEquals(25, atualizado.pontuacaoTotal);
        Usuario professorAtualizado = Usuario.findById(professor.id);
        org.junit.jupiter.api.Assertions.assertEquals(0, professorAtualizado.pontos);
    }

    @Test
    void visualizacaoValidaIdentificadorEExistenciaDoCurso() {
        given()
        .when()
                .post("/cursos/{courseId}/visualizacoes", "id-invalido")
        .then()
                .statusCode(400);

        given()
        .when()
                .post("/cursos/{courseId}/visualizacoes", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void avaliacaoExigeInscricaoEConclusao() {
        Curso curso = criarCurso("Curso ainda não concluído");

        given()
                .contentType("application/json")
                .body(Map.of("nota", 5))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(403);

        criarInscricaoEProgresso(aluno, curso, StatusProgresso.EM_ANDAMENTO);
        given()
                .contentType("application/json")
                .body(Map.of("nota", 5))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(400);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void avaliacaoValidaNotaEIdentificadorDoCurso() {
        Curso curso = criarCurso("Curso para validar nota");
        criarInscricaoEProgresso(aluno, curso, StatusProgresso.CONCLUIDO);

        given()
                .contentType("application/json")
                .body("{\"nota\":0}")
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body("{\"nota\":6}")
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body("{\"nota\":null}")
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body("{\"nota\":5}")
        .when()
                .post("/cursos/{courseId}/avaliacoes", "id-invalido")
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body("{\"nota\":5}")
        .when()
                .post("/cursos/{courseId}/avaliacoes", new ObjectId().toString())
        .then()
                .statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void avaliacaoDuplicadaRetorna409SemDuplicarPontos() {
        Curso curso = criarCurso("Curso com avaliação única");
        criarInscricaoEProgresso(aluno, curso, StatusProgresso.CONCLUIDO);

        given()
                .contentType("application/json")
                .body(Map.of("nota", 4))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(201)
                .body("pontosGerados", equalTo(40));

        given()
                .contentType("application/json")
                .body(Map.of("nota", 4))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(409);

        org.junit.jupiter.api.Assertions.assertEquals(
                40,
                cursoRepository.findById(curso.id).pontuacaoTotal);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void consultaSeAlunoJaAvaliouCurso() {
        Curso curso = criarCurso("Curso com consulta de avaliação");
        criarInscricaoEProgresso(aluno, curso, StatusProgresso.CONCLUIDO);

        given()
        .when()
                .get("/cursos/{courseId}/avaliacoes/minha", curso.id.toString())
        .then()
                .statusCode(200)
                .body("avaliado", equalTo(false));

        given()
                .contentType("application/json")
                .body(Map.of("nota", 5))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(201);

        given()
        .when()
                .get("/cursos/{courseId}/avaliacoes/minha", curso.id.toString())
        .then()
                .statusCode(200)
                .body("avaliado", equalTo(true));
    }

    @Test
    void notasDiferentesAtualizamMediaPontuacaoESaldoDoCriador() {
        Curso curso = criarCurso("Curso com média");
        criarInscricaoEProgresso(aluno, curso, StatusProgresso.CONCLUIDO);

        given()
                .header("Authorization", "Bearer " + JwtUtils.generateToken(ALUNO_EMAIL, "ALUNO"))
                .contentType("application/json")
                .body(Map.of("nota", 5, "comentario", "Excelente"))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(201)
                .body("pontosGerados", equalTo(50));

        Usuario segundoAluno = criarUsuario(SEGUNDO_ALUNO_EMAIL, "Segundo Aluno", Perfil.ALUNO);
        criarInscricaoEProgresso(segundoAluno, curso, StatusProgresso.CONCLUIDO);
        given()
                .header("Authorization", "Bearer " + JwtUtils.generateToken(SEGUNDO_ALUNO_EMAIL, "ALUNO"))
                .contentType("application/json")
                .body(Map.of("nota", 3))
        .when()
                .post("/cursos/{courseId}/avaliacoes", curso.id.toString())
        .then()
                .statusCode(201)
                .body("pontosGerados", equalTo(30))
                .body("avaliacaoMedia", equalTo(4.0f))
                .body("pontuacaoTotal", equalTo(80));

        String tokenProfessor = JwtUtils.generateToken(PROFESSOR_EMAIL, "PROFESSOR");
        given()
                .header("Authorization", "Bearer " + tokenProfessor)
        .when()
                .get("/usuario/me")
        .then()
                .statusCode(200)
                .body("pontos", equalTo(80));

        given()
                .header("Authorization", "Bearer " + tokenProfessor)
        .when()
                .get("/usuario/me/pontos")
        .then()
                .statusCode(200)
                .body("usuarioId", equalTo(professor.id.toString()))
                .body("pontos", equalTo(80))
                .body("cursosCriados.find { it.cursoId == '%s' }.visualizacoes".formatted(curso.id), equalTo(0))
                .body("cursosCriados.find { it.cursoId == '%s' }.avaliacaoMedia".formatted(curso.id),
                        equalTo(4.0f))
                .body("cursosCriados.find { it.cursoId == '%s' }.pontuacaoTotal".formatted(curso.id), equalTo(80));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void atualizarProgressoDeConclusaoContinuaFuncionando() {
        Curso curso = criarCursoComAula("Curso para concluir");
        criarInscricaoEProgresso(aluno, curso, StatusProgresso.NAO_INICIADO);
        String aulaId = curso.aulas.get(0).id.toString();

        given()
                .contentType("application/json")
                .body(Map.of("aulaId", aulaId, "concluida", true))
        .when()
                .put("/alunos/me/cursos/{courseId}/progresso", curso.id.toString())
        .then()
                .statusCode(200)
                .body("status", equalTo("CONCLUIDO"))
                .body("aulasConcluidas", org.hamcrest.Matchers.hasItem(aulaId))
                .body("concluidoEm", notNullValue());
    }

    private Curso criarCurso(String titulo) {
        Curso curso = new Curso();
        curso.titulo = titulo + " " + new ObjectId();
        curso.autorId = professor.id.toString();
        curso.status = StatusCurso.PUBLICADO;
        curso.visualizacoes = 0L;
        curso.pontuacaoTotal = 0;
        cursoRepository.persist(curso);
        cursosTeste.add(curso);
        return curso;
    }

    private Curso criarCursoComAula(String titulo) {
        Curso curso = criarCurso(titulo);
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = "Aula de conclusão";
        aula.ordem = 1;
        curso.aulas.add(aula);
        cursoRepository.update(curso);
        return curso;
    }

    private void criarInscricaoEProgresso(Usuario usuario, Curso curso, StatusProgresso status) {
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = usuario.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricaoRepository.persist(inscricao);

        Progresso progresso = Progresso.novo(usuario.id.toString(), curso.id.toString());
        progresso.status = status;
        progresso.percentual = status == StatusProgresso.CONCLUIDO ? 100 : 0;
        progressoRepository.persist(progresso);
    }

    private Usuario criarUsuario(String email, String nome, Perfil perfil) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = email;
        usuario.perfil = perfil;
        usuario.pontos = 0;
        usuario.persist();
        usuariosTeste.add(usuario);
        return usuario;
    }

    private void removerUsuarioAnterior(String email) {
        Usuario anterior = Usuario.find("email", email).firstResult();
        if (anterior != null) {
            anterior.delete();
        }
    }
}
