package br.com.bb.bbdemy.modules.catalog.service;

import br.com.bb.bbdemy.modules.catalog.dto.CursoCatalogoDTO;
import br.com.bb.bbdemy.modules.catalog.model.Curso;
import br.com.bb.bbdemy.modules.catalog.repository.CursoRepository;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

@ApplicationScoped
public class CursoService {

    private static final int RESUMO_MAX_LENGTH = 160;

    @Inject
    CursoRepository cursoRepository;

    public List<CursoCatalogoDTO> listarPublicados(int page, int size) {
        return cursoRepository.findPublished()
                .page(Page.of(page, size))
                .list()
                .stream()
                .map(this::toCatalogoDTO)
                .toList();
    }

    private CursoCatalogoDTO toCatalogoDTO(Curso curso) {
        return new CursoCatalogoDTO(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                resumir(curso.descricao),
                curso.autorId,
                curso.categoria);
    }

    private String resumir(String descricao) {
        if (descricao == null || descricao.length() <= RESUMO_MAX_LENGTH) {
            return descricao;
        }
        return descricao.substring(0, RESUMO_MAX_LENGTH).stripTrailing() + "...";
    }
}
