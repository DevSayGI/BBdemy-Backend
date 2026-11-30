package com.example.demo;

import static io.restassured.RestAssured.given;

import com.example.demo.model.Aula;
import com.example.demo.model.Curso;
import com.example.demo.model.FeedbackRecomendacao;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.FeedbackRecomendacaoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.path.json.JsonPath;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Testes do BE-15 (GET /alunos/me/recomendacoes) com o modelo de embeddings ligado.
// O banco de testes pode ter cursos de outros testes, então as conferências olham só os cursos criados aqui.
@QuarkusTest
class RecomendacaoResourceTest {

    private static final String ALUNO_EMAIL = "aluno.be15@teste.com";
    private static final String URL = "/alunos/me/recomendacoes";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    FeedbackRecomendacaoRepository feedbackRepository;

    private final List<Curso> cursos = new ArrayList<>();
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        removerAluno();
        aluno = new Usuario();
        aluno.nome = "Aluna BE-15";
        aluno.email = ALUNO_EMAIL;
        aluno.perfil = Perfil.ALUNO;
        aluno.persist();
    }

    @AfterEach
    void tearDown() {
        for (Curso curso : cursos) {
            inscricaoRepository.delete("cursoId", curso.id.toString());
            cursoRepository.deleteById(curso.id);
        }
        cursos.clear();
        removerAluno();
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void recomendaPrimeiroOCursoMaisParecidoComOHistorico() {
        Curso feito = criarCurso("Programação em Java para iniciantes", "Programação",
                "Variáveis, laços, orientação a objetos e coleções em Java.", StatusCurso.PUBLICADO);
        inscrever(feito);
        Curso parecido = criarCurso("Desenvolvimento de APIs REST com Java e Spring", "Programação",
                "Crie serviços web em Java com Spring Boot, controllers e testes.", StatusCurso.PUBLICADO);
        Curso diferente = criarCurso("Técnicas de atendimento ao cliente na agência", "Atendimento",
                "Como receber o cliente, ouvir reclamações e oferecer produtos bancários.", StatusCurso.PUBLICADO);

        List<Map<String, Object>> itens = recomendacoesDosMeusCursos();

        List<String> ordem = itens.stream().map(item -> (String) item.get("id")).toList();
        Assertions.assertEquals(List.of(parecido.id.toString(), diferente.id.toString()), ordem);
        Assertions.assertEquals("IA", itens.get(0).get("origem"));
        Assertions.assertEquals("Programação", itens.get(0).get("categoria"));
        Assertions.assertEquals("Porque você está aprendendo sobre Programação.", itens.get(0).get("motivo"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void todaRecomendacaoTemMotivo() {
        inscrever(criarCurso("Excel para análise de dados", "Dados",
                "Fórmulas, tabelas dinâmicas e gráficos.", StatusCurso.PUBLICADO));
        criarCurso("Power BI do zero", "Dados", "Painéis e indicadores.", StatusCurso.PUBLICADO);
        criarCurso("Oratória para reuniões", "Comunicação", "Falar em público com segurança.", StatusCurso.PUBLICADO);

        List<Map<String, Object>> itens = recomendacoesDosMeusCursos();

        Assertions.assertEquals(2, itens.size());
        itens.forEach(item -> {
            Assertions.assertNotNull(item.get("motivo"));
            Assertions.assertFalse(((String) item.get("motivo")).isBlank());
        });
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void soRecomendaCursosPublicadosEmQueONaoEstaInscrito() {
        Curso inscrito = criarCurso("Segurança da informação", "Segurança", "Senhas e phishing.", StatusCurso.PUBLICADO);
        inscrever(inscrito);
        Curso publicado = criarCurso("Criptografia básica", "Segurança", "Chaves e certificados.", StatusCurso.PUBLICADO);
        criarCurso("Curso em revisão", "Segurança", "Ainda não aprovado.", StatusCurso.EM_REVISAO);
        criarCurso("Curso rascunho", "Segurança", "Rascunho.", StatusCurso.RASCUNHO);
        criarCurso("Curso rejeitado", "Segurança", "Rejeitado.", StatusCurso.REJEITADO);

        List<String> ids = recomendacoesDosMeusCursos().stream().map(item -> (String) item.get("id")).toList();

        Assertions.assertEquals(List.of(publicado.id.toString()), ids);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "PROFESSOR")
    void naoRecomendaCursoCriadoPeloProprioUsuario() {
        inscrever(criarCurso("Gestão de projetos", "Gestão", "Escopo e prazos.", StatusCurso.PUBLICADO));
        Curso meu = criarCurso("Scrum na prática", "Gestão", "Sprints e cerimônias.", StatusCurso.PUBLICADO);
        meu.autorId = aluno.id.toString();
        cursoRepository.update(meu);
        Curso outro = criarCurso("Kanban para equipes", "Gestão", "Fluxo contínuo.", StatusCurso.PUBLICADO);

        List<String> ids = recomendacoesDosMeusCursos().stream().map(item -> (String) item.get("id")).toList();

        Assertions.assertEquals(List.of(outro.id.toString()), ids);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void semHistoricoUsaFallbackComOsMaisProcurados() {
        Curso popular = criarCurso("Curso popular", "Geral", "Muitos alunos.", StatusCurso.PUBLICADO);
        Curso novo = criarCurso("Curso novo", "Geral", "Sem alunos ainda.", StatusCurso.PUBLICADO);
        for (int i = 0; i < 3; i++) {
            Inscricao inscricao = new Inscricao();
            inscricao.usuarioId = new ObjectId().toString();
            inscricao.cursoId = popular.id.toString();
            inscricao.persist();
        }

        List<Map<String, Object>> itens = recomendacoesDosMeusCursos();

        Assertions.assertEquals(List.of(popular.id.toString(), novo.id.toString()),
                itens.stream().map(item -> (String) item.get("id")).toList());
        Assertions.assertEquals("FALLBACK", itens.get(0).get("origem"));
        Assertions.assertEquals("Um dos cursos mais procurados da plataforma.", itens.get(0).get("motivo"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void feedbackPodeSerAtualizadoESeuValorVoltaNaRecomendacao() {
        Curso curso = criarCurso("Curso avaliado", "Geral", "Curso para feedback.", StatusCurso.PUBLICADO);

        given()
                .contentType("application/json")
                .body(Map.of("util", false, "origem", "FALLBACK"))
        .when()
                .post(URL + "/" + curso.id + "/feedback")
        .then()
                .statusCode(204);

        given()
                .contentType("application/json")
                .body(Map.of("util", true, "origem", "FALLBACK"))
        .when()
                .post(URL + "/" + curso.id + "/feedback")
        .then()
                .statusCode(204);

        List<FeedbackRecomendacao> feedbacks = feedbackRepository.list("usuarioId", aluno.id.toString());
        Assertions.assertEquals(1, feedbacks.size());
        Assertions.assertTrue(feedbacks.get(0).util);
        Assertions.assertEquals("FALLBACK", feedbacks.get(0).origem);

        Map<String, Object> recomendacao = recomendacoesDosMeusCursos().get(0);
        Assertions.assertEquals(Boolean.TRUE, recomendacao.get("util"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void limiteInvalidoRetorna400() {
        given().queryParam("limite", 0).get(URL).then().statusCode(400);
        given().queryParam("limite", 21).get(URL).then().statusCode(400);
    }

    @Test
    void semTokenRetorna401() {
        given().auth().none().get(URL).then().statusCode(401);
    }

    // ---------- Auxiliares ----------

    private List<Map<String, Object>> recomendacoesDosMeusCursos() {
        Set<String> meus = cursos.stream().map(curso -> curso.id.toString()).collect(Collectors.toSet());
        JsonPath json = given().queryParam("limite", 20).get(URL).then().statusCode(200).extract().jsonPath();
        List<Map<String, Object>> todos = json.getList("");
        return todos.stream().filter(item -> meus.contains((String) item.get("id"))).toList();
    }

    private Curso criarCurso(String titulo, String categoria, String descricao, StatusCurso status) {
        Curso curso = new Curso();
        curso.titulo = titulo;
        curso.categoria = categoria;
        curso.descricao = descricao;
        curso.status = status;
        curso.autorId = new ObjectId().toString();
        curso.criadoEm = Instant.now();
        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = "Introdução: " + titulo;
        aula.ordem = 1;
        curso.aulas = new ArrayList<>(List.of(aula));
        cursoRepository.persist(curso);
        cursos.add(curso);
        return curso;
    }

    private void inscrever(Curso curso) {
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = aluno.id.toString();
        inscricao.cursoId = curso.id.toString();
        inscricao.criadoEm = Instant.now();
        inscricao.persist();
    }

    private void removerAluno() {
        Usuario usuario = Usuario.find("email", ALUNO_EMAIL).firstResult();
        if (usuario != null) {
            feedbackRepository.delete("usuarioId", usuario.id.toString());
            inscricaoRepository.delete("usuarioId", usuario.id.toString());
            usuario.delete();
        }
    }
}
