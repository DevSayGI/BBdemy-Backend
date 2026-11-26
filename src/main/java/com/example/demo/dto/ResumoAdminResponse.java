package com.example.demo.dto;

public record ResumoAdminResponse(
        long cursosAtivos,
        long usuariosAtivos,
        long cursosPendentes) {
}
