package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.demo.model.StatusCurso;
import org.junit.jupiter.api.Test;

class StatusCursoTest {

    @Test
    void converteValoresLegadosParaStatusDoFrontend() {
        assertEquals(StatusCurso.EM_REVISAO, StatusCurso.valueOf("DRAFT").canonico());
        assertEquals(StatusCurso.EM_REVISAO, StatusCurso.valueOf("PENDENTE").canonico());
        assertEquals(StatusCurso.PUBLICADO, StatusCurso.valueOf("PUBLISHED").canonico());
        assertEquals(StatusCurso.PUBLICADO, StatusCurso.valueOf("APROVADO").canonico());
        assertEquals(StatusCurso.RASCUNHO, StatusCurso.valueOf("ARCHIVED").canonico());
    }

    @Test
    void normalizaStatusRecebidosPelaApi() {
        assertEquals(StatusCurso.RASCUNHO, StatusCurso.deApi("RASCUNHO"));
        assertEquals(StatusCurso.EM_REVISAO, StatusCurso.deApi("PENDENTE"));
        assertEquals(StatusCurso.EM_REVISAO, StatusCurso.deApi("DRAFT"));
        assertEquals(StatusCurso.PUBLICADO, StatusCurso.deApi("PUBLISHED"));
        assertEquals(StatusCurso.PUBLICADO, StatusCurso.deApi("PUBLICADO"));
        assertEquals(StatusCurso.REJEITADO, StatusCurso.deApi("REJEITADO"));
    }
}
