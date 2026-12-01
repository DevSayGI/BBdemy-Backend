package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

// BE-21: toda resposta de erro segue o formato { "status": ..., "error": "..." }.
@QuarkusTest
class ErroPadraoTest {

    @Test
    @TestSecurity(user = "aluno.erro@teste.com", roles = "ALUNO")
    void cursoInexistenteDevolve404Padronizado() {
        given().when().get("/cursos/{id}", new ObjectId().toString())
                .then().statusCode(404)
                .contentType("application/json")
                .body("status", equalTo(404))
                .body("error", not(startsWith("HTTP ")));
    }

    @Test
    @TestSecurity(user = "aluno.erro@teste.com", roles = "ALUNO")
    void idInvalidoDevolve400ComMensagemDoServico() {
        given().when().get("/cursos/{id}", "id-invalido")
                .then().statusCode(400)
                .contentType("application/json")
                .body("status", equalTo(400))
                .body("error", not(startsWith("HTTP ")));
    }

    @Test
    void rotaInexistenteDevolve404Padronizado() {
        given().when().get("/rota-que-nao-existe")
                .then().statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Recurso não encontrado."));
    }

    @Test
    @TestSecurity(user = "aluno.erro@teste.com", roles = "ALUNO")
    void perfilSemPermissaoDevolve403Padronizado() {
        given().when().get("/usuario")
                .then().statusCode(403)
                .body("status", equalTo(403))
                .body("error", equalTo("Você não tem permissão para esta ação."));
    }

    @Test
    void jsonMalformadoDevolve400Padronizado() {
        given().contentType("application/json").body("{ isso nao e json")
                .when().post("/auth/login")
                .then().statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void loginInvalidoUsaOMesmoFormato() {
        given().contentType("application/json")
                .body("{\"login\": \"ninguem@teste.com\", \"senha\": \"errada\"}")
                .when().post("/auth/login")
                .then().statusCode(401)
                .body("status", equalTo(401))
                .body("error", equalTo("Credenciais inválidas"));
    }

    @Test
    void semLoginContinuaDevolvendo401() {
        given().when().get("/usuario/me").then().statusCode(401);
    }
}
