package com.example.demo.service;

import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Usuario;
import com.example.demo.repository.InscricaoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;

@ApplicationScoped
public class InscricaoService {

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoService progressoService;

    // Resultado da inscrição: "nova" diz se o documento acabou de ser criado (201) ou já existia (200).
    public record Resultado(Inscricao inscricao, boolean nova) {
    }

    // Inscreve o usuário autenticado num curso aprovado. Repetir a chamada não duplica a inscrição
    // (a sala de aula do front chama de novo quando o curso ainda não vem com iniciado = true).
    public Resultado inscrever(String courseId) {
        Curso curso = acessoCursoService.buscarCursoAprovado(courseId);
        Usuario usuario = acessoCursoService.usuarioAutenticado();
        String usuarioId = usuario.id.toString();
        String cursoId = curso.id.toString();

        Inscricao existente = inscricaoRepository.buscar(usuarioId, cursoId);
        if (existente != null) {
            return new Resultado(existente, false);
        }

        Inscricao inscricao = new Inscricao();
        inscricao.usuarioId = usuarioId;
        inscricao.cursoId = cursoId;
        inscricao.criadoEm = Instant.now();
        inscricaoRepository.persist(inscricao);
        // Seção 3.7 do documento: a inscrição cria o progresso (BE-12), em 0% e "não iniciado".
        progressoService.criarSeNaoExistir(usuarioId, cursoId);
        return new Resultado(inscricao, true);
    }
}
