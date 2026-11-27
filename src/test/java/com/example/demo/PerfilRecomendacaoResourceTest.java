package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import com.example.demo.model.Perfil;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.ProgressoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Testes do BE-14: dados de perfil (área, interesses, categorias) e histórico para a recomendação.
@QuarkusTest
class PerfilRecomendacaoResourceTest {

    private static final String EMAIL = "aluno.be14@teste.com";
    private static final String SEM_CADASTRO = "sem.cadastro.be14@teste.com";
    private static final String PERFIL = "/usuario/me";
    private static final String DADOS = "/recomendacoes/perfil";

    @Inject
    ProgressoRepository progressoRepository;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        tearDown();
        usuario = new Usuario();
        usuario.nome = "Aluna BE-14";
        usuario.email = EMAIL;
        usuario.perfil = Perfil.ALUNO;
        usuario.pontos = 0;
        usuario.persist();
    }

    @AfterEach
    void tearDown() {
        Usuario existente = Usuario.find("email", EMAIL).firstResult();
        if (existente != null) {
            progressoRepository.delete("usuarioId", existente.id.toString());
            existente.delete();
        }
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void salvaEDevolveOsDadosDePerfil() {
        given().contentType("application/json")
                .body(Map.of(
                        "nome", "Aluna BE-14",
                        "area", "  Tecnologia ",
                        "interesses", List.of(" Java ", "Dados", "", "Java"),
                        "categoriasFavoritas", List.of("Programação")))
                .when().put(PERFIL)
                .then().statusCode(200)
                .body("area", equalTo("Tecnologia"))
                .body("interesses", contains("Java", "Dados"))
                .body("categoriasFavoritas", contains("Programação"));

        given().when().get(PERFIL)
                .then().statusCode(200)
                .body("area", equalTo("Tecnologia"))
                .body("interesses", contains("Java", "Dados"))
                .body("categoriasFavoritas", contains("Programação"));
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void naoApagaOsDadosQuandoOsCamposNaoVem() {
        usuario.area = "Negócios";
        usuario.interesses = new ArrayList<>(List.of("Vendas"));
        usuario.categoriasFavoritas = new ArrayList<>(List.of("Gestão"));
        usuario.update();

        given().contentType("application/json")
                .body(Map.of("nome", "Nome Novo"))
                .when().put(PERFIL)
                .then().statusCode(200)
                .body("nome", equalTo("Nome Novo"))
                .body("area", equalTo("Negócios"))
                .body("interesses", contains("Vendas"))
                .body("categoriasFavoritas", contains("Gestão"));
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void listaVaziaLimpaOsInteresses() {
        usuario.interesses = new ArrayList<>(List.of("Vendas"));
        usuario.update();

        given().contentType("application/json")
                .body(Map.of("nome", "Aluna BE-14", "interesses", List.of()))
                .when().put(PERFIL)
                .then().statusCode(200)
                .body("interesses", empty());
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void usuarioAntigoSemCamposDevolveListasVazias() {
        usuario.interesses = null;
        usuario.categoriasFavoritas = null;
        usuario.update();

        given().when().get(PERFIL)
                .then().statusCode(200)
                .body("area", nullValue())
                .body("interesses", empty())
                .body("categoriasFavoritas", empty());

        given().when().get(DADOS)
                .then().statusCode(200)
                .body("interesses", empty())
                .body("categorias", empty());
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void dadosDaRecomendacaoTrazemPerfilEHistorico() {
        usuario.area = "Tecnologia";
        usuario.interesses = new ArrayList<>(List.of("Java"));
        usuario.categoriasFavoritas = new ArrayList<>(List.of("Programação"));
        usuario.update();
        criarProgresso("curso-concluido", StatusProgresso.CONCLUIDO);
        criarProgresso("curso-andamento", StatusProgresso.EM_ANDAMENTO);
        criarProgresso("curso-nao-iniciado", StatusProgresso.NAO_INICIADO);

        given().when().get(DADOS)
                .then().statusCode(200)
                .body("usuarioId", equalTo(usuario.id.toString()))
                .body("area", equalTo("Tecnologia"))
                .body("interesses", contains("Java"))
                .body("categorias", contains("Programação"))
                .body("cursosConcluidos", contains("curso-concluido"))
                .body("cursosEmAndamento", contains("curso-andamento"));
    }

    @Test
    void dadosDaRecomendacaoExigemLogin() {
        given().when().get(DADOS).then().statusCode(401);
    }

    @Test
    @TestSecurity(user = SEM_CADASTRO, roles = "ALUNO")
    void usuarioSemCadastroRecebe404() {
        given().when().get(DADOS).then().statusCode(404);
    }

    @Test
    @TestSecurity(user = EMAIL, roles = "ALUNO")
    void ignoraItensNulosNaLista() {
        given().contentType("application/json")
                .body(Map.of("nome", "Aluna BE-14", "interesses", Arrays.asList("Java", null)))
                .when().put(PERFIL)
                .then().statusCode(200)
                .body("interesses", contains("Java"));
    }

    private void criarProgresso(String cursoId, StatusProgresso status) {
        Progresso progresso = Progresso.novo(usuario.id.toString(), cursoId);
        progresso.status = status;
        progressoRepository.persist(progresso);
    }
}
