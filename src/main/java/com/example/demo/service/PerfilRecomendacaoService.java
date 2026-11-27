package com.example.demo.service;

import com.example.demo.dto.RecomendacaoPerfilDTO;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

// Junta os dados de perfil e o histórico do usuário que a recomendação usa (BE-14)
@ApplicationScoped
public class PerfilRecomendacaoService {

    public RecomendacaoPerfilDTO obterDadosUsuario(Usuario usuario) {
        List<Progresso> progressos = Progresso.list("usuarioId", usuario.id.toString());

        return new RecomendacaoPerfilDTO(
                usuario.id.toString(),
                usuario.area,
                usuario.interesses == null ? List.of() : usuario.interesses,
                usuario.categoriasFavoritas == null ? List.of() : usuario.categoriasFavoritas,
                cursosComStatus(progressos, StatusProgresso.CONCLUIDO),
                cursosComStatus(progressos, StatusProgresso.EM_ANDAMENTO));
    }

    // Remove espaços extras, itens vazios e repetidos; null continua null (campo não enviado)
    public static List<String> limpar(List<String> valores) {
        if (valores == null) {
            return null;
        }
        return List.copyOf(valores.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
    }

    private static List<String> cursosComStatus(List<Progresso> progressos, StatusProgresso status) {
        return progressos.stream()
                .filter(p -> p.status == status)
                .map(p -> p.cursoId)
                .toList();
    }
}
