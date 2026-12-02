package com.example.demo.dto;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

// Formato único das respostas de erro da API: { "status": 404, "error": "Curso não encontrado." }
public record ErroResponse(int status, String error) {

    public static Response resposta(Response.Status status, String mensagem) {
        return resposta(status.getStatusCode(), mensagem);
    }

    public static Response resposta(int status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErroResponse(status, mensagem))
                .build();
    }
}
