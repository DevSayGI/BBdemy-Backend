package com.example.demo.dto;

// Corpo do PUT /alunos/me/cursos/{id}/progresso, igual ao que o front envia.
// concluida = false só registra que o aluno abriu a aula.
public record ProgressoRequest(String aulaId, Boolean concluida) {
}
