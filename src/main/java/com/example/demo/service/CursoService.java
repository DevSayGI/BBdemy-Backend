package com.example.demo.service;

import com.example.demo.dto.CursoDTO;
import com.example.demo.model.Curso;
import com.example.demo.model.CursoStatus;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;

@ApplicationScoped
public class CursoService {

    public Curso criarCurso(CursoDTO dto, String autorId) {

        if (dto.titulo == null || dto.titulo.isBlank()) {
            throw new IllegalArgumentException("Título é obrigatório");
        }

        if (dto.descricao == null || dto.descricao.isBlank()) {
            throw new IllegalArgumentException("Descrição é obrigatória");
        }

        if (dto.categoria == null || dto.categoria.isBlank()) {
            throw new IllegalArgumentException("Categoria é obrigatória");
        }

        Curso curso = new Curso();

        curso.titulo = dto.titulo;
        curso.descricao = dto.descricao;
        curso.categoria = dto.categoria;

        curso.autorId = autorId;

        curso.status = CursoStatus.RESUMO;

        curso.dataCriacao = LocalDateTime.now();

        curso.persist();

        return curso;
    }
}