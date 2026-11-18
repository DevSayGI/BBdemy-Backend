package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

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

// Testes do BE-11: inscrição (POST /cursos/{id}/inscricoes) e acesso aos conteúdos
// pelo GET /cursos/{id} (campos iniciado e materiais), no formato que o front consome.
@QuarkusTest
class InscricaoResourceTest {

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

        // Aula 1: vídeo + apostila PDF + planilha. Aula 2: vídeo + leitura sem link.
        Aula aula1 = criarAula("Aula 1", 1);
        aula1.conteudos.add(criarConteudo("Apostila", Conteudo.Tipo.TEXTO, 2, "https://cdn.example.com/apostila.pdf"));
        aula1.conteudos.add(criarConteudo("Vídeo da aula 1", Conteudo.Tipo.VIDEO, 1, "https://cdn.example.com/aula1.mp4"));
        aula1.conteudos.add(criarConteudo("Planilha", Conteudo.Tipo.EXERCICIO, 3, "https://cdn.example.com/dados.xlsx?v=2"));
        Aula aula2 = criarAula("Aula 2", 2);
        aula2.conteudos.add(criarConteudo("Vídeo da aula 2", Conteudo.Tipo.VIDEO, 1, "https://cdn.example.com/aula2.mp4"));
        aula2.conteudos.add(criarConteudo("Leitura", Conteudo.Tipo.TEXTO, 2, null));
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

    // ---------- POST /cursos/{id}/inscricoes ----------

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveInscreverAlunoEmCursoAprovado() {
        given()
        .when()
                .post("/cursos/{id}/inscricoes", curso.id.toString())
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
                .post("/cursos/{id}/inscricoes", curso.id.toString())
                .then().statusCode(201)
                .extract().path("id");

        given()
        .when()
                .post("/cursos/{id}/inscricoes", curso.id.toString())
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

        given().post("/cursos/{id}/inscricoes", curso.id.toString()).then().statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveRetornar404AoInscreverEmCursoInexistente() {
        given().post("/cursos/{id}/inscricoes", new ObjectId().toString()).then().statusCode(404);
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void deveRetornar400ComIdInvalido() {
        given().post("/cursos/{id}/inscricoes", "id-invalido").then().statusCode(400);
    }

    @Test
    void deveRetornar401SemAutenticacao() {
        given().auth().none()
                .post("/cursos/{id}/inscricoes", curso.id.toString())
                .then().statusCode(401);
    }

    // ---------- GET /cursos/{id}: iniciado e materiais ----------

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoSemInscricaoVeMateriaisSemLink() {
        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                // O front só abre o curso quando o status é "PUBLICADO".
                .body("status", equalTo("PUBLICADO"))
                .body("iniciado", equalTo(false))
                .body("materiais", hasSize(2))
                .body("materiais[0].nome", equalTo("Apostila"))
                .body("materiais[0].url", nullValue());
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void alunoInscritoRecebeIniciadoEMateriaisComLink() {
        criarInscricaoDoAluno();
        String aula1Id = curso.aulas.get(1).id.toString();

        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("iniciado", equalTo(true))
                // O vídeo principal fica em aulas[].videoUrl; a leitura sem link não vira material.
                .body("materiais", hasSize(2))
                .body("materiais[0].nome", equalTo("Apostila"))
                .body("materiais[0].tipo", equalTo("PDF"))
                .body("materiais[0].url", equalTo("https://cdn.example.com/apostila.pdf"))
                .body("materiais[0].aulaId", equalTo(aula1Id))
                .body("materiais[1].nome", equalTo("Planilha"))
                .body("materiais[1].tipo", equalTo("PLANILHA"))
                .body("aulas[0].videoUrl", equalTo("https://cdn.example.com/aula1.mp4"));
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void detalheMostraIniciadoDepoisDaInscricaoPelaApi() {
        given().post("/cursos/{id}/inscricoes", curso.id.toString()).then().statusCode(201);

        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("iniciado", equalTo(true))
                .body("materiais[0].url", notNullValue());
    }

    @Test
    @TestSecurity(user = PROFESSOR_EMAIL, roles = "PROFESSOR")
    void professorAutorVeLinksSemPrecisarSeInscrever() {
        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("iniciado", equalTo(false))
                .body("materiais[0].url", notNullValue());
    }

    @Test
    @TestSecurity(user = OUTRO_PROFESSOR_EMAIL, roles = "PROFESSOR")
    void professorQueNaoEAutorPrecisaSeInscrever() {
        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("materiais[0].url", nullValue());
    }

    @Test
    @TestSecurity(user = ADMIN_EMAIL, roles = "ADMIN")
    void adminVeLinksDosMateriais() {
        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("materiais[0].url", notNullValue());
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void cursoSemAulasRetornaMateriaisVazio() {
        criarInscricaoDoAluno();
        curso.aulas = new ArrayList<>();
        cursoRepository.update(curso);

        given()
        .when()
                .get("/cursos/{id}", curso.id.toString())
        .then()
                .statusCode(200)
                .body("aulas", hasSize(0))
                .body("materiais", hasSize(0));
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

    private Conteudo criarConteudo(String titulo, Conteudo.Tipo tipo, int ordem, String url) {
        Conteudo conteudo = new Conteudo();
        conteudo.id = new ObjectId();
        conteudo.titulo = titulo;
        conteudo.tipo = tipo;
        conteudo.ordem = ordem;
        conteudo.urlMaterial = url;
        conteudo.duracaoSegundos = 300;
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
