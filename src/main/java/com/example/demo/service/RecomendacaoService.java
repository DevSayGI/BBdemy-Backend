package com.example.demo.service;

import com.example.demo.dto.CursoRecomendadoDTO;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class RecomendacaoService {

    public List<CursoRecomendadoDTO> recomendarComFallback(
            Usuario usuario,
            List<Curso> cursosDisponiveis
    ) {

        try {

            // Futuro motor IA
            return recomendarPorIA(usuario);

        } catch (Exception ex) {

            return recomendarPorCategorias(usuario,
                    cursosDisponiveis);
        }
    }

    private List<CursoRecomendadoDTO> recomendarPorIA(
            Usuario usuario) {

        throw new RuntimeException(
                "IA indisponível");
    }

    private List<CursoRecomendadoDTO>
    recomendarPorCategorias(
            Usuario usuario,
            List<Curso> cursosDisponiveis) {

        return cursosDisponiveis.stream()
                .filter(c -> c.status ==
                        StatusCurso.PUBLISHED)
                .filter(c ->
                        usuario.categoriasFavoritas
                                .contains(c.categoria))
                .limit(5)
                .map(c ->
                        new CursoRecomendadoDTO(
                                c.id.toString(),
                                c.titulo,
                                c.categoria,
                                "Categoria favorita"
                        ))
                .toList();
    }
}