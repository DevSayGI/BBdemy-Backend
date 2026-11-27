package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.example.demo.model.Perfil;
import com.example.demo.model.Usuario;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import java.util.Map;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AdminUsuarioResourceTest {

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.nome = "Usuário para gestão";
        usuario.email = "usuario-" + new ObjectId() + "@teste.com";
        usuario.perfil = Perfil.ALUNO;
        usuario.persist();
    }

    @AfterEach
    void tearDown() {
        if (usuario != null && usuario.id != null) {
            usuario.delete();
        }
    }

    @Test
    @TestSecurity(user = "admin-usuarios@teste.com", roles = "ADMIN")
    void administradorPodeAtribuirQualquerPerfilExistente() {
        for (Perfil perfil : Perfil.values()) {
            given()
                    .contentType("application/json")
                    .body(Map.of("perfil", perfil.name()))
            .when()
                    .put("/admin/usuarios/{id}/perfil", usuario.id.toString())
            .then()
                    .statusCode(200)
                    .body("id", equalTo(usuario.id.toString()))
                    .body("perfil", equalTo(perfil.name()));

            usuario = Usuario.findById(usuario.id);
            org.junit.jupiter.api.Assertions.assertEquals(perfil, usuario.perfil);
        }
    }

    @Test
    @TestSecurity(user = "aluno-usuarios@teste.com", roles = "ALUNO")
    void usuarioSemPerfilAdminNaoPodeAlterarPerfil() {
        given()
                .contentType("application/json")
                .body(Map.of("perfil", "PROFESSOR"))
        .when()
                .put("/admin/usuarios/{id}/perfil", usuario.id.toString())
        .then()
                .statusCode(403);

        usuario = Usuario.findById(usuario.id);
        org.junit.jupiter.api.Assertions.assertEquals(Perfil.ALUNO, usuario.perfil);
    }

    @Test
    @TestSecurity(user = "admin-usuarios@teste.com", roles = "ADMIN")
    void rejeitaIdentificadorInvalidoEUsuarioInexistente() {
        given()
                .contentType("application/json")
                .body(Map.of("perfil", "ADMIN"))
        .when()
                .put("/admin/usuarios/{id}/perfil", "id-invalido")
        .then()
                .statusCode(400);

        given()
                .contentType("application/json")
                .body(Map.of("perfil", "ADMIN"))
        .when()
                .put("/admin/usuarios/{id}/perfil", new ObjectId().toString())
        .then()
                .statusCode(404);
    }
}
