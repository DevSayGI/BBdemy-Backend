package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Perfil;
import com.example.demo.model.CursoStatus;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.util.Map;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Seção 2.4.5: com a IA indisponível, a recomendação continua funcionando pelo fallback.
@QuarkusTest
@TestProfile(RecomendacaoSemIaTest.IaDesligada.class)
class RecomendacaoSemIaTest {

    public static class IaDesligada implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("bbdemy.ia.habilitada", "false");
        }
    }

    private static final String ALUNO_EMAIL = "aluno.be15.semia@teste.com";

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    private Usuario aluno;
    private Curso feito;
    private Curso candidato;

    @BeforeEach
    void setUp() {
        Usuario antigo = Usuario.find("email", ALUNO_EMAIL).firstResult();
        if (antigo != null) {
            inscricaoRepository.delete("usuarioId", antigo.id.toString());
            antigo.delete();
        }
        aluno = new Usuario();
        aluno.nome = "Aluna sem IA";
        aluno.email = ALUNO_EMAIL;
        aluno.perfil = Perfil.ALUNO;
        aluno.persist();

        feito = criarCurso("Curso já feito sem IA");
        candidato = criarCurso("Curso candidato sem IA");
        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = aluno.id.toString();
        inscricao.cursoId = feito.id.toString();
        inscricao.persist();
    }

    @AfterEach
    void tearDown() {
        inscricaoRepository.delete("usuarioId", aluno.id.toString());
        cursoRepository.deleteById(feito.id);
        cursoRepository.deleteById(candidato.id);
        aluno.delete();
    }

    @Test
    @TestSecurity(user = ALUNO_EMAIL, roles = "ALUNO")
    void usaFallbackMesmoComHistorico() {
        given()
                .queryParam("limite", 20)
        .when()
                .get("/alunos/me/recomendacoes")
        .then()
                .statusCode(200)
                .body("id", hasItem(candidato.id.toString()))
                .body("origem", everyItem(equalTo("FALLBACK")));
    }

    private Curso criarCurso(String titulo) {
        Curso curso = new Curso();
        curso.titulo = titulo;
        curso.categoria = "Geral";
        curso.status = CursoStatus.PUBLISHED;
        curso.autorId = new ObjectId().toString();
        cursoRepository.persist(curso);
        return curso;
    }
}
