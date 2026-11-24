package com.example.demo.service;

import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.MaterialCurso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.bson.types.ObjectId;
import org.jboss.logging.Logger;

@ApplicationScoped
public class CursoDetalheService {

    private static final Logger LOG = Logger.getLogger(CursoDetalheService.class);

    @Inject
    CursoRepository cursoRepository;

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    SimilaridadeCursoService similaridadeCursoService;

    public CursoDetalheResponse buscar(String id, SecurityIdentity identity) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new BadRequestException("id deve ser um ObjectId válido.");
        }

        Curso curso = cursoRepository.findById(new ObjectId(id));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }
        StatusCurso status = curso.status == null ? StatusCurso.RASCUNHO : curso.status.canonico();
        boolean podeVerInformacoesDeEnvio = podeVerNaoPublicado(curso, identity);
        if (status != StatusCurso.PUBLICADO && !podeVerInformacoesDeEnvio) {
            throw new NotFoundException("Curso não encontrado.");
        }

        CursoDetalheResponse detalhes = resposta(curso, podeVerInformacoesDeEnvio);
        if (status != StatusCurso.EM_REVISAO || !podeVerInformacoesDeEnvio) {
            return detalhes;
        }

        try {
            List<CursoSemelhanteResponse> cursosSemelhantes = similaridadeCursoService.buscarSemelhantes(
                    curso.titulo,
                    curso.descricao,
                    curso.categoria,
                    curso.id.toString());
            return detalhes.comCursosSemelhantes(cursosSemelhantes);
        } catch (Exception e) {
            LOG.warn("Falha ao consultar cursos semelhantes para os detalhes do curso.", e);
            return detalhes;
        }
    }

    public CursoDetalheResponse resposta(Curso curso) {
        return resposta(curso, true);
    }

    private CursoDetalheResponse resposta(Curso curso, boolean incluirEnviadoEm) {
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
        List<CursoDetalheResponse.HistoricoItem> historico = new ArrayList<>();
        if (incluirEnviadoEm) {
            if (curso.historico != null) {
                historico.addAll(curso.historico.stream()
                        .map(evento -> new CursoDetalheResponse.HistoricoItem(
                                evento.tipo,
                                evento.em,
                                evento.por,
                                evento.motivo))
                        .toList());
            }
            if (curso.criadoEm != null && historico.stream().noneMatch(evento -> "CRIADO".equals(evento.tipo()))) {
                historico.add(0, new CursoDetalheResponse.HistoricoItem(
                        "CRIADO",
                        curso.criadoEm,
                        autor == null ? "Instrutor" : autor.nome(),
                        null));
            }
            if (curso.enviadoEm != null && historico.stream()
                    .noneMatch(evento -> "ENVIADO".equals(evento.tipo()) && curso.enviadoEm.equals(evento.em()))) {
                historico.add(new CursoDetalheResponse.HistoricoItem(
                        "ENVIADO",
                        curso.enviadoEm,
                        autor == null ? "Instrutor" : autor.nome(),
                        null));
            }
            historico.sort(Comparator.comparing(
                    CursoDetalheResponse.HistoricoItem::em,
                    Comparator.nullsFirst(Comparator.naturalOrder())));
        }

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
                (curso.status == null ? StatusCurso.RASCUNHO : curso.status.canonico()).name(),
                curso.avaliacaoMedia,
                curso.autorId,
                autor == null ? null : autor.nome(),
                autor,
                materiais(curso, podeAcessar),
                iniciado,
                aulas.size(),
                totalConteudos,
                duracaoTotal,
                aulas,
                incluirEnviadoEm ? curso.enviadoEm : null,
                historico,
                List.of(),
                curso.visualizacoes == null ? 0L : curso.visualizacoes,
                curso.pontuacaoTotal == null ? 0 : curso.pontuacaoTotal);
    }

    // Quem ainda não tem acesso vê o nome e o tipo dos materiais, mas não o link.
    private List<MaterialCurso> materiais(Curso curso, boolean comUrl) {
        if (curso.materiais == null) {
            return List.of();
        }
        if (comUrl) {
            return curso.materiais;
        }
        return curso.materiais.stream()
                .filter(Objects::nonNull)
                .map(material -> {
                    MaterialCurso semLink = new MaterialCurso();
                    semLink.id = material.id;
                    semLink.nome = material.nome;
                    semLink.tipo = material.tipo;
                    semLink.url = null;
                    semLink.aulaId = material.aulaId;
                    return semLink;
                })
                .toList();
    }

    private boolean podeVerNaoPublicado(Curso curso, SecurityIdentity identity) {
        if (identity.hasRole("ADMIN")) {
            return true;
        }
        if (!identity.hasRole("PROFESSOR") || curso.autorId == null) {
            return false;
        }
        String email = identity.getPrincipal().getName();
        if (email == null) {
            return false;
        }
        Usuario usuario = Usuario.find("email", email.trim().toLowerCase()).firstResult();
        return usuario != null && usuario.id.toString().equals(curso.autorId);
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
