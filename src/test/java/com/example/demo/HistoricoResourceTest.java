package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import com.example.demo.model.Aula;
import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Testes do BE-13 (GET /alunos/me/cursos), seguindo o caso CT10 (Casos_de_Teste.md).
@QuarkusTest
class HistoricoResourceTest {

    private static final String ALUNO_EMAIL = "aluno.be13@teste.com";
    private static final String OUTRO_ALUNO_EMAIL = "outro.aluno.be13@teste.com";
    private static final String HISTORICO = "/alunos/me/cursos";
    private static final String PROGRESSO = "/alunos/me/cursos/{id}/progresso";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoRepository progressoRepository;

    private final List<Curso> cursos = new ArrayList<>();
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        removerUsuarios();
        aluno = criarUsuario(ALUNO_EMAIL, "Aluna BE-13");
        criarUsuario(OUTRO_ALUNO_EMAIL, "Outro Aluno BE-13");
    }

    @AfterEach
    void tearDown() {
        for (Curso curso : cursos) {
            inscricaoRepository.delete("cursoId", curso.id.toString());
            progressoRepository.delete("cursoId", curso.id.toString());
            cursoRepository.deleteById(curso.id);
        }
        cursos.clear();
        removerUsuarios();
    }

    // CT10 - Consultar histórico de progresso
    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void mostraCursosNaoIniciadosEmAndamentoEConcluidos() throws InterruptedException {
        Curso naoIniciado = criarCurso("Curso não iniciado", "Gestão", 2);
        Curso emAndamento = criarCurso("Curso em andamento", "Tecnologia", 2);
        Curso concluido = criarCurso("Curso concluído", "Dados", 1);

        inscrever(naoIniciado);
        Thread.sleep(5);
        inscrever(concluido);
        concluir(concluido, 0);
        Thread.sleep(5);
        inscrever(emAndamento);
        concluir(emAndamento, 0);

        // Do último acesso para o mais antigo.
        given()
        .when()
                .get(HISTORICO)
        .then()
                .statusCode(200)
                .body("", hasSize(3))
                .body("id", contains(
                        emAndamento.id.toString(),
                        concluido.id.toString(),
                        naoIniciado.id.toString()))
                .body("[0].titulo", equalTo("Curso em andamento"))
                .body("[0].categoria", equalTo("Tecnologia"))
                .body("[0].progresso.cursoId", equalTo(emAndamento.id.toString()))
                .body("[0].progresso.percentual", equalTo(50))
                .body("[0].progresso.status", equalTo("EM_ANDAMENTO"))
                .body("[1].progresso.percentual", equalTo(100))
                .body("[1].progresso.status", equalTo("CONCLUIDO"))
                .body("[2].progresso.percentual", equalTo(0))
                .body("[2].progresso.status", equalTo("NAO_INICIADO"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void semInscricoesRetornaListaVazia() {
        given().get(HISTORICO).then().statusCode(200).body("", hasSize(0));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void naoMostraCursosDeOutroAluno() {
        Curso meu = criarCurso("Meu curso", "Tecnologia", 1);
        Curso alheio = criarCurso("Curso de outro aluno", "Tecnologia", 1);
        inscrever(meu);
        Usuario outro = Usuario.find("email", OUTRO_ALUNO_EMAIL).firstResult();
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = outro.id.toString();
        inscricao.cursoId = alheio.id.toString();
        inscricao.persist();

        given().get(HISTORICO).then().statusCode(200).body("id", contains(meu.id.toString()));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoQueSaiuDePublicadoContinuaNoHistorico() {
        Curso curso = criarCurso("Curso arquivado depois", "Tecnologia", 1);
        inscrever(curso);
        concluir(curso, 0);
        curso.status = StatusCurso.EM_REVISAO;
        cursoRepository.update(curso);

        given()
        .when()
                .get(HISTORICO)
        .then()
                .statusCode(200)
                .body("id", contains(curso.id.toString()))
                .body("[0].progresso.status", equalTo("CONCLUIDO"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoApagadoSaiDoHistorico() {
        Curso apagado = criarCurso("Curso apagado", "Tecnologia", 1);
        Curso mantido = criarCurso("Curso mantido", "Tecnologia", 1);
        inscrever(apagado);
        inscrever(mantido);
        cursoRepository.deleteById(apagado.id);

        given().get(HISTORICO).then().statusCode(200).body("id", contains(mantido.id.toString()));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void inscricaoAntigaSemProgressoApareceComoNaoIniciada() {
        Curso curso = criarCurso("Curso de inscrição antiga", "Tecnologia", 2);
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = aluno.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricao.criadoEm = Instant.now();
        inscricao.persist();

        given()
        .when()
                .get(HISTORICO)
        .then()
                .statusCode(200)
                .body("[0].progresso.percentual", equalTo(0))
                .body("[0].progresso.totalAulas", equalTo(2))
                .body("[0].progresso.status", equalTo("NAO_INICIADO"));
    }

    @Test
    void semTokenRetorna401() {
        given().auth().none().get(HISTORICO).then().statusCode(401);
    }

    // ---------- Auxiliares ----------

    private Curso criarCurso(String titulo, String categoria, int quantidadeDeAulas) {
        Curso curso = new Curso();
        curso.titulo = titulo;
        curso.categoria = categoria;
        curso.autorId = new ObjectId().toString();
        curso.status = StatusCurso.PUBLICADO;
        curso.aulas = new ArrayList<>();
        for (int i = 1; i <= quantidadeDeAulas; i++) {
            Aula aula = new Aula();
            aula.id = new ObjectId();
            aula.titulo = "Aula " + i;
            aula.ordem = i;
            aula.dataCriacao = Instant.now();
            curso.aulas.add(aula);
        }
        cursoRepository.persist(curso);
        cursos.add(curso);
        return curso;
    }

    private void inscrever(Curso curso) {
        given().post("/cursos/{id}/inscricoes", curso.id.toString()).then().statusCode(201);
    }

    private void concluir(Curso curso, int indiceDaAula) {
        given()
                .contentType("application/json")
                .body(Map.of("aulaId", curso.aulas.get(indiceDaAula).id.toString(), "concluida", true))
                .put(PROGRESSO, curso.id.toString())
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
