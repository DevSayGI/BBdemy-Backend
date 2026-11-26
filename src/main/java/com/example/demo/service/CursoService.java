package com.example.demo.service;

import com.example.demo.dto.CursoAulaRequest;
import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.dto.CursoCreateRequest;
import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.dto.CursoDoProfessorResponse;
import com.example.demo.dto.ConteudoRequest;
import com.example.demo.dto.CursoMaterialRequest;
import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.dto.VisualizacaoResponse;
import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.MaterialCurso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jboss.logging.Logger;
import org.bson.types.ObjectId;

@ApplicationScoped
public class CursoService {

    private static final int RESUMO_MAX_LENGTH = 160;
    private static final Logger LOG = Logger.getLogger(CursoService.class);

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    CursoDetalheService cursoDetalheService;

    @Inject
    SimilaridadeCursoService similaridadeCursoService;

    @Inject
    SecurityIdentity identity;

    public List<CursoCatalogoDTO> listarPublicados(Integer page, Integer size) {
        return listarPublicados(page, size, null, null, null, null);
    }

    public List<CursoCatalogoDTO> listarPublicados(
            Integer page,
            Integer size,
            String nome,
            String categoria,
            String autor,
            String assunto) {
        String nomeNormalizado = normalizarFiltro(nome);
        String categoriaNormalizada = normalizarFiltro(categoria);
        String autorNormalizado = normalizarFiltro(autor);
        String assuntoNormalizado = normalizarFiltro(assunto);

        boolean possuiFiltros = !nomeNormalizado.isEmpty()
                || !categoriaNormalizada.isEmpty()
                || !autorNormalizado.isEmpty()
                || !assuntoNormalizado.isEmpty();
        if (!possuiFiltros) {
            var consulta = cursoRepository.findPublished();
            if (page != null || size != null) {
                int pagina = page == null ? 0 : page;
                int tamanho = size == null ? 12 : size;
                consulta.page(Page.of(pagina, tamanho));
            }
            return consulta.list()
                    .stream()
                    .map(this::toCatalogoDTO)
                    .toList();
        }

        List<Curso> cursos = cursoRepository.findPublished().list().stream()
                .filter(Objects::nonNull)
                .filter(curso -> nomeNormalizado.isEmpty()
                        || normalizarFiltro(curso.titulo).contains(nomeNormalizado))
                .filter(curso -> categoriaNormalizada.isEmpty()
                        || normalizarFiltro(curso.categoria).equals(categoriaNormalizada))
                .filter(curso -> assuntoNormalizado.isEmpty()
                        || normalizarFiltro(curso.descricao).contains(assuntoNormalizado))
                .toList();

        if (!autorNormalizado.isEmpty()) {
            List<ObjectId> idsAutores = cursos.stream()
                    .map(curso -> curso.autorId)
                    .filter(Objects::nonNull)
                    .filter(ObjectId::isValid)
                    .map(ObjectId::new)
                    .distinct()
                    .toList();
            Set<String> autoresCorrespondentes = new HashSet<>();
            if (!idsAutores.isEmpty()) {
                for (Usuario usuario : Usuario.find("_id in ?1", idsAutores).list().stream()
                        .map(Usuario.class::cast)
                        .toList()) {
                    if (usuario.nome != null && normalizarFiltro(usuario.nome).contains(autorNormalizado)) {
                        autoresCorrespondentes.add(usuario.id.toString());
                    }
                }
            }
            cursos = cursos.stream()
                    .filter(curso -> autoresCorrespondentes.contains(curso.autorId))
                    .toList();
        }

        if (page != null || size != null) {
            int pagina = page == null ? 0 : page;
            int tamanho = size == null ? 12 : size;
            cursos = cursos.stream()
                    .skip((long) pagina * tamanho)
                    .limit(tamanho)
                    .toList();
        }

        return cursos.stream()
                .map(this::toCatalogoDTO)
                .toList();
    }

    private static String normalizarFiltro(String valor) {
        return valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
    }
  
    public VisualizacaoResponse registrarVisualizacao(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        Curso curso = cursoRepository.incrementarVisualizacoes(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        return new VisualizacaoResponse(
                curso.id.toString(),
                curso.visualizacoes == null ? 0L : curso.visualizacoes);
    }

    public List<CursoDoProfessorResponse> listarDoProfessorAutenticado() {
        Usuario professor = usuarioAutenticado();
        if (!identity.hasRole("PROFESSOR") && !identity.hasRole("ADMIN")) {
            throw new ForbiddenException("Somente professores podem listar seus cursos.");
        }
        return cursoRepository.find("autorId", professor.id.toString())
                .list()
                .stream()
                .filter(Objects::nonNull)
                .map(curso -> CursoDoProfessorResponse.from(
                        curso,
                        inscricaoRepository.contarPorCurso(curso.id.toString())))
                .toList();
    }

    public CursoDetalheResponse salvar(CursoCreateRequest request, String id) {
        validarRequest(request);
        Usuario usuario = usuarioAutenticado();
        if (!identity.hasRole("PROFESSOR") && !identity.hasRole("ADMIN")) {
            throw new ForbiddenException("Somente professores podem criar ou editar cursos.");
        }

        Curso curso;
        if (id == null) {
            curso = new Curso();
            curso.autorId = usuario.id.toString();
            curso.criadoEm = Instant.now();
            curso.registrarEvento("CRIADO", curso.criadoEm, usuario.nome, null);
        } else {
            if (!ObjectId.isValid(id)) {
                throw new BadRequestException("id deve ser um ObjectId válido.");
            }
            curso = cursoRepository.findById(new ObjectId(id));
            if (curso == null) {
                throw new NotFoundException("Curso não encontrado.");
            }
            if (!identity.hasRole("ADMIN") && !usuario.id.toString().equals(curso.autorId)) {
                throw new ForbiddenException("Você não pode editar este curso.");
            }
            StatusCurso statusAtual = curso.status == null
                    ? StatusCurso.RASCUNHO
                    : curso.status.canonico();
            if (!identity.hasRole("ADMIN")
                    && statusAtual != StatusCurso.RASCUNHO
                    && statusAtual != StatusCurso.REJEITADO) {
                throw new BadRequestException("Somente rascunhos ou cursos rejeitados podem ser editados.");
            }
        }

        curso.titulo = request.titulo().trim();
        curso.descricao = request.descricao();
        curso.categoria = request.categoria();
        Map<String, String> idsAulas = new HashMap<>();
        curso.aulas = mapearAulas(request.aulas(), curso.aulas, idsAulas);
        if (request.materiais() != null) {
            curso.materiais = mapearMateriais(request.materiais(), idsAulas);
        } else if (curso.materiais == null) {
            curso.materiais = new ArrayList<>();
        }

        StatusCurso statusResultante;
        if (request.status() != null) {
            StatusCurso status = StatusCurso.deApi(request.status());
            if (status != StatusCurso.RASCUNHO && status != StatusCurso.EM_REVISAO) {
                throw new BadRequestException("Um curso só pode ser salvo como RASCUNHO ou EM_REVISAO.");
            }
            statusResultante = status;
        } else if (curso.status == null) {
            statusResultante = StatusCurso.RASCUNHO;
        } else {
            statusResultante = curso.status.canonico();
        }

        if (statusResultante == StatusCurso.EM_REVISAO) {
            validarCursoParaRevisao(curso);
        }

        curso.status = statusResultante;
        if (statusResultante == StatusCurso.EM_REVISAO) {
            curso.enviadoEm = Instant.now();
            curso.motivoRejeicao = null;
            curso.registrarEvento("ENVIADO", curso.enviadoEm, usuario.nome, null);
        }

        if (id == null) {
            cursoRepository.persist(curso);
        } else {
            cursoRepository.update(curso);
        }
        List<CursoSemelhanteResponse> cursosSemelhantes;
        try {
            cursosSemelhantes = similaridadeCursoService.buscarSemelhantes(
                    curso.titulo,
                    curso.descricao,
                    curso.categoria,
                    curso.id.toString());
        } catch (Exception e) {
            LOG.warn("Falha ao consultar cursos semelhantes; o salvamento do curso foi concluído.", e);
            cursosSemelhantes = List.of();
        }
        return cursoDetalheService.resposta(curso).comCursosSemelhantes(cursosSemelhantes);
    }

    private void validarCursoParaRevisao(Curso curso) {
        if (curso.aulas == null || curso.aulas.isEmpty()) {
            throw new BadRequestException("O curso deve possuir pelo menos uma aula para envio à revisão.");
        }

        for (Aula aula : curso.aulas) {
            if (aula == null) {
                throw new BadRequestException("Cada aula do curso deve possuir conteúdo.");
            }

            boolean possuiConteudo = (aula.tipo != null && !aula.tipo.isBlank())
                    || (aula.conteudos != null && aula.conteudos.stream().anyMatch(Objects::nonNull))
                    || possuiMaterialVinculado(aula, curso);
            if (!possuiConteudo) {
                throw new BadRequestException("Cada aula deve possuir pelo menos um conteúdo.");
            }

            boolean possuiVideo = ("VIDEO".equalsIgnoreCase(aula.tipo) && urlHttpValida(aula.videoUrl))
                    || (aula.conteudos != null && aula.conteudos.stream()
                            .filter(Objects::nonNull)
                            .anyMatch(conteudo -> conteudo.tipo == Conteudo.Tipo.VIDEO
                                    && urlHttpValida(conteudo.urlMaterial)))
                    || possuiVideoEmMaterialVinculado(aula, curso);
            if (!possuiVideo) {
                throw new BadRequestException("Cada aula deve possuir pelo menos um conteúdo do tipo VIDEO.");
            }
        }

        validarVinculosDeMateriaisVideo(curso);
    }

    private boolean possuiMaterialVinculado(Aula aula, Curso curso) {
        return aula.id != null
                && curso.materiais != null
                && curso.materiais.stream()
                        .filter(Objects::nonNull)
                        .anyMatch(material -> aula.id.toString().equals(material.aulaId));
    }

    private boolean possuiVideoEmMaterialVinculado(Aula aula, Curso curso) {
        return aula.id != null
                && curso.materiais != null
                && curso.materiais.stream()
                        .filter(Objects::nonNull)
                        .anyMatch(material -> "VIDEO".equalsIgnoreCase(material.tipo)
                                && aula.id.toString().equals(material.aulaId)
                                && urlHttpValida(material.url));
    }

    private void validarVinculosDeMateriaisVideo(Curso curso) {
        if (curso.materiais == null) {
            return;
        }
        Set<String> idsAulas = curso.aulas.stream()
                .filter(Objects::nonNull)
                .filter(aula -> aula.id != null)
                .map(aula -> aula.id.toString())
                .collect(java.util.stream.Collectors.toSet());
        boolean urlInvalida = curso.materiais.stream()
                .filter(Objects::nonNull)
                .filter(material -> "VIDEO".equalsIgnoreCase(material.tipo))
                .anyMatch(material -> !urlHttpValida(material.url));
        if (urlInvalida) {
            throw new BadRequestException("Materiais do tipo VIDEO devem possuir uma URL HTTP ou HTTPS.");
        }
        boolean vinculoInvalido = curso.materiais.stream()
                .filter(Objects::nonNull)
                .filter(material -> "VIDEO".equalsIgnoreCase(material.tipo))
                .anyMatch(material -> material.aulaId != null
                        && !material.aulaId.isBlank()
                        && !idsAulas.contains(material.aulaId));
        if (vinculoInvalido) {
            throw new BadRequestException("Materiais do tipo VIDEO devem estar vinculados a uma aula existente.");
        }
    }

    private boolean urlHttpValida(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String protocolo = uri.getScheme();
            return uri.isAbsolute()
                    && uri.getHost() != null
                    && protocolo != null
                    && (protocolo.equalsIgnoreCase("http") || protocolo.equalsIgnoreCase("https"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private CursoCatalogoDTO toCatalogoDTO(Curso curso) {
        List<String> aulas = curso.aulas == null
                ? List.of()
                : curso.aulas.stream()
                        .filter(Objects::nonNull)
                        .map(aula -> aula.titulo)
                        .toList();
        StatusCurso status = curso.status == null ? StatusCurso.RASCUNHO : curso.status.canonico();
        return new CursoCatalogoDTO(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                curso.descricao,
                resumir(curso.descricao),
                curso.autorId,
                aulas,
                curso.categoria,
                curso.avaliacaoMedia,
                status.name()
            );
    }

    private Usuario usuarioAutenticado() {
        String email = identity.getPrincipal().getName();
        Usuario usuario = email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
        if (usuario == null) {
            throw new ForbiddenException("Usuário autenticado não está cadastrado.");
        }
        return usuario;
    }

    private void validarRequest(CursoCreateRequest request) {
        if (request == null || request.titulo() == null || request.titulo().isBlank()) {
            throw new BadRequestException("O título do curso é obrigatório.");
        }
    }

    private List<Aula> mapearAulas(
            List<CursoAulaRequest> requests,
            List<Aula> atuais,
            Map<String, String> idsAulas) {
        if (requests == null) {
            List<Aula> resultado = atuais == null ? new ArrayList<>() : atuais;
            resultado.stream()
                    .filter(Objects::nonNull)
                    .filter(aula -> aula.id != null)
                    .forEach(aula -> idsAulas.put(aula.id.toString(), aula.id.toString()));
            return resultado;
        }
        List<Aula> resultado = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            CursoAulaRequest request = requests.get(i);
            if (request == null) {
                continue;
            }
            Aula existente = buscarAulaAtual(request.id(), atuais);
            Aula aula = existente == null ? new Aula() : existente;
            aula.id = idAula(request.id(), existente);
            if (request.id() != null) {
                idsAulas.put(request.id(), aula.id.toString());
            }
            idsAulas.put(aula.id.toString(), aula.id.toString());
            aula.titulo = request.titulo();
            aula.tipo = request.tipo();
            aula.videoUrl = request.videoUrl();
            aula.duracaoMin = request.duracaoMin();
            if (request.conteudos() != null) {
                aula.conteudos = mapearConteudos(request.conteudos());
            }
            aula.ordem = i + 1;
            if (aula.dataCriacao == null) {
                aula.dataCriacao = Instant.now();
            }
            resultado.add(aula);
        }
        return resultado;
    }

    private Aula buscarAulaAtual(String id, List<Aula> atuais) {
        if (id == null || !ObjectId.isValid(id) || atuais == null) {
            return null;
        }
        ObjectId objectId = new ObjectId(id);
        return atuais.stream()
                .filter(Objects::nonNull)
                .filter(aula -> objectId.equals(aula.id))
                .findFirst()
                .orElse(null);
    }

    private ObjectId idAula(String id, Aula existente) {
        if (existente != null && existente.id != null) {
            return existente.id;
        }
        return id != null && ObjectId.isValid(id) ? new ObjectId(id) : new ObjectId();
    }

    private List<Conteudo> mapearConteudos(List<ConteudoRequest> requests) {
        List<Conteudo> resultado = new ArrayList<>();
        Set<Integer> ordens = new HashSet<>();
        for (ConteudoRequest request : requests) {
            if (request == null
                    || request.titulo() == null || request.titulo().isBlank()
                    || request.tipo() == null
                    || request.ordem() == null || request.ordem() < 0
                    || request.duracaoSegundos() != null && request.duracaoSegundos() < 0
                    || request.urlMaterial() != null && !urlHttpValida(request.urlMaterial())) {
                throw new BadRequestException("Cada conteúdo deve possuir título, tipo e ordem válidos.");
            }
            if (!ordens.add(request.ordem())) {
                throw new BadRequestException("A ordem dos conteúdos deve ser única dentro da aula.");
            }
            Conteudo conteudo = new Conteudo();
            conteudo.id = new ObjectId();
            conteudo.titulo = request.titulo().trim();
            conteudo.tipo = request.tipo();
            conteudo.ordem = request.ordem();
            conteudo.urlMaterial = request.urlMaterial();
            conteudo.duracaoSegundos = request.duracaoSegundos() == null ? 0 : request.duracaoSegundos();
            conteudo.resumo = request.resumo();
            conteudo.embedding = request.embedding();
            conteudo.dataCriacao = Instant.now();
            resultado.add(conteudo);
        }
        return resultado;
    }

    private List<MaterialCurso> mapearMateriais(
            List<CursoMaterialRequest> requests,
            Map<String, String> idsAulas) {
        if (requests == null) {
            return new ArrayList<>();
        }
        return requests.stream()
                .filter(Objects::nonNull)
                .map(request -> {
                    MaterialCurso material = new MaterialCurso();
                    material.id = request.id() == null || request.id().isBlank()
                            ? new ObjectId().toString()
                            : request.id();
                    material.nome = request.nome();
                    material.tipo = request.tipo();
                    material.url = request.url();
                    material.aulaId = request.aulaId() == null || request.aulaId().isBlank()
                            ? null
                            : idsAulas.getOrDefault(request.aulaId(), request.aulaId());
                    return material;
                })
                .toList();
    }

    private String resumir(String descricao) {
        if (descricao == null || descricao.length() <= RESUMO_MAX_LENGTH) {
            return descricao;
        }
        return descricao.substring(0, RESUMO_MAX_LENGTH).stripTrailing() + "...";
    }
}
