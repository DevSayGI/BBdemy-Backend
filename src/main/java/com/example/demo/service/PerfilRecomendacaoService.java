package com.example.demo.service;

import com.example.demo.dto.RecomendacaoPerfilDTO;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class PerfilRecomendacaoService {

    public RecomendacaoPerfilDTO obterDadosUsuario(Usuario usuario) {

        List<Progresso> progressos =
                Progresso.list("usuarioId", usuario.id.toString());

        List<String> concluidos =
                progressos.stream()
                        .filter(p -> p.status == StatusProgresso.CONCLUIDO)
                        .map(p -> p.cursoId.toString())
                        .toList();

        List<String> andamento =
                progressos.stream()
                        .filter(p -> p.status == StatusProgresso.EM_ANDAMENTO)
                        .map(p -> p.cursoId.toString())
                        .toList();

        return new RecomendacaoPerfilDTO(
                usuario.id.toString(),
                usuario.area,
                usuario.interesses,
                usuario.categoriasFavoritas,
                concluidos,
                andamento
        );
    }
}