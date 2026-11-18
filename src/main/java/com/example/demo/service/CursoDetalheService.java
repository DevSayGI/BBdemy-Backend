package com.example.demo.service;

import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.bson.types.ObjectId;

@ApplicationScoped
public class CursoDetalheService {

    @Inject
    CursoRepository cursoRepository;

    @Inject
    AcessoCursoService acessoCursoService;

    // Só cursos publicados têm detalhes visíveis, igual ao catálogo.
    public CursoDetalheResponse buscarPublicado(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new BadRequestException("id deve ser um ObjectId válido.");
        }

        Curso curso = cursoRepository.findById(new ObjectId(id));
        if (curso == null || curso.status != StatusCurso.APROVADO) {
            throw new NotFoundException("Curso não encontrado.");
        }

        // As aulas ficam embutidas no curso (Curso -> Aula -> Conteudo).
        List<CursoDetalheResponse.AulaItem> aulas = curso.aulas == null
                ? List.of()
                : curso.aulas.stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingInt(a -> a.ordem))
                        .map(CursoDetalheResponse.AulaItem::from)
                        .toList();

        int totalConteudos = aulas.stream().mapToInt(a -> a.conteudos().size()).sum();
        int duracaoTotal = aulas.stream().mapToInt(CursoDetalheResponse.AulaItem::duracaoSegundos).sum();
        CursoDetalheResponse.Autor autor = buscarAutor(curso.autorId);

        // BE-11: "iniciado" diz se o usuário já se inscreveu; o link dos materiais
        // só vai para quem pode acessar os conteúdos (inscrito, professor autor ou admin).
        Usuario usuario = acessoCursoService.usuarioAtual();
        boolean iniciado = acessoCursoService.estaInscrito(usuario, curso);
        boolean podeAcessar = acessoCursoService.podeAcessarConteudo(usuario, curso);

        return new CursoDetalheResponse(
                curso.id.toString(),
                curso.titulo,
                curso.descricao,
                curso.categoria,
                CursoDetalheResponse.statusParaFront(curso.status),
                curso.avaliacaoMedia,
                curso.autorId,
                autor == null ? null : autor.nome(),
                autor,
                aulas.size(),
                totalConteudos,
                duracaoTotal,
                aulas,
                CursoDetalheResponse.MaterialItem.listar(curso.aulas, podeAcessar),
                iniciado);
    }

    // Retorna null se o autor não existir mais; a página continua funcionando.
    private CursoDetalheResponse.Autor buscarAutor(String autorId) {
        if (autorId == null || !ObjectId.isValid(autorId)) {
            return null;
        }
        Usuario autor = Usuario.findById(new ObjectId(autorId));
        return autor == null ? null : new CursoDetalheResponse.Autor(autorId, autor.nome);
    }
}
