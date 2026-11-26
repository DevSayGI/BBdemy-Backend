package com.example.demo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.example.demo.model.Curso;
import com.example.demo.model.Perfil;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AdminResumoResourceTest {

    @Inject
    CursoRepository cursoRepository;

    private Curso publicado;
    private Curso pendente;
    private Usuario usuario;
    private long cursosAtivosAntes;
    private long usuariosAntes;
    private long cursosPendentesAntes;

    @BeforeEach
    void setUp() {
        cursosAtivosAntes = cursoRepository.findPublished().count();
        usuariosAntes = Usuario.count();
        cursosPendentesAntes = cursoRepository.findPending().count();

        publicado = criarCurso(StatusCurso.PUBLICADO);
        pendente = criarCurso(StatusCurso.EM_REVISAO);
        usuario = new Usuario();
        usuario.nome = "Usuário resumo";
        usuario.email = "admin-resumo-" + System.nanoTime() + "@teste.com";
        usuario.perfil = Perfil.ALUNO;
        usuario.persist();
    }

    @AfterEach
    void tearDown() {
        if (publicado != null && publicado.id != null) {
            cursoRepository.deleteById(publicado.id);
        }
        if (pendente != null && pendente.id != null) {
            cursoRepository.deleteById(pendente.id);
        }
        if (usuario != null && usuario.id != null) {
            usuario.delete();
        }
    }

    @Test
    @TestSecurity(user = "admin-resumo@teste.com", roles = "ADMIN")
    void retornaTotaisEsperadosParaOPainelAdmin() {
        given()
        .when()
                .get("/admin/resumo")
        .then()
                .statusCode(200)
                .body("cursosAtivos", equalTo((int) cursosAtivosAntes + 1))
                .body("usuariosAtivos", equalTo((int) usuariosAntes + 1))
                .body("cursosPendentes", equalTo((int) cursosPendentesAntes + 1));
    }

    @Test
    @TestSecurity(user = "aluno-resumo@teste.com", roles = "ALUNO")
    void restringeResumoAAdministradores() {
        given()
        .when()
                .get("/admin/resumo")
        .then()
                .statusCode(403);
    }

    private Curso criarCurso(StatusCurso status) {
        Curso curso = new Curso();
        curso.titulo = "Curso resumo " + status;
        curso.status = status;
        curso.persist();
        return curso;
    }
}
