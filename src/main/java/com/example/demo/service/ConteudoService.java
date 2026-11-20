package com.example.demo.service;

import com.example.demo.dto.AulaRequest;
import com.example.demo.dto.ConteudoRequest;
import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.net.MalformedURLException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.types.ObjectId;

@ApplicationScoped
public class ConteudoService {

    @Inject
    CursoRepository cursoRepository;

    @Inject
    SecurityIdentity identity;

    public Aula criarAula(String courseId, AulaRequest request) {
        ObjectId cursoObjectId = converterId(courseId, "courseId");
        Curso curso = buscarCurso(cursoObjectId);
        validarAcessoAoCurso(curso);
        validarAulaRequest(request);

        List<Aula> aulas = curso.aulas == null
                ? new ArrayList<>()
                : curso.aulas.stream()
                        .filter(aula -> aula != null)
                        .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        curso.aulas = aulas;
        if (aulas.stream().anyMatch(aula -> aula.ordem == request.ordem())) {
            throw new BadRequestException("Já existe uma aula com essa ordem neste curso.");
        }

        Aula aula = new Aula();
        aula.id = new ObjectId();
        aula.titulo = request.titulo().trim();
        aula.ordem = request.ordem();
        aula.dataCriacao = Instant.now();
        aula.conteudos = request.conteudos().stream()
                .map(this::criarConteudo)
                .toList();

        validarOrdensDosConteudos(aula.conteudos);
        // validarAulaPossuiVideo(aula);

        aulas.add(aula);
        cursoRepository.update(curso);
        return aula;
    }

    public Conteudo adicionarConteudo(String courseId, String aulaId, ConteudoRequest request) {
        ObjectId cursoObjectId = converterId(courseId, "courseId");
        ObjectId aulaObjectId = converterId(aulaId, "aulaId");
        Curso curso = buscarCurso(cursoObjectId);
        validarAcessoAoCurso(curso);
        Aula aula = curso.aulas == null
                ? null
                : curso.aulas.stream()
                        .filter(item -> item != null && aulaObjectId.equals(item.id))
                        .findFirst()
                        .orElse(null);

        if (aula == null) {
            throw new NotFoundException("Aula não encontrada neste curso.");
        }

        validarConteudoRequest(request);
        List<Conteudo> conteudosAtuais = aula.conteudos == null
                ? new ArrayList<>()
                : aula.conteudos.stream()
                        .filter(item -> item != null)
                        .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        if (conteudosAtuais.stream().anyMatch(item -> item.ordem == request.ordem())) {
            throw new BadRequestException("Já existe um conteúdo com essa ordem nesta aula.");
        }

        Conteudo conteudo = criarConteudo(request);
        Aula aulaValidada = new Aula();
        aulaValidada.id = aula.id;
        aulaValidada.titulo = aula.titulo;
        aulaValidada.ordem = aula.ordem;
        aulaValidada.dataCriacao = aula.dataCriacao;
        aulaValidada.conteudos = new ArrayList<>(conteudosAtuais);
        aulaValidada.conteudos.add(conteudo);

        // validarAulaPossuiVideo(aulaValidada);

        aula.conteudos = aulaValidada.conteudos;
        cursoRepository.update(curso);
        return conteudo;
    }

    private Curso buscarCurso(ObjectId cursoId) {
        Curso curso = cursoRepository.findById(cursoId);
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return curso;
    }

    private void validarAcessoAoCurso(Curso curso) {
        if (identity.hasRole("ADMIN")) {
            return;
        }

        String email = identity.getPrincipal().getName();
        Usuario usuario = email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
        if (!identity.hasRole("PROFESSOR")
                || usuario == null
                || curso.autorId == null
                || !usuario.id.toString().equals(curso.autorId)) {
            throw new ForbiddenException("Você não pode alterar aulas ou conteúdos deste curso.");
        }
    }

    private ObjectId converterId(String id, String campo) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new BadRequestException(campo + " deve ser um ObjectId válido.");
        }
        return new ObjectId(id);
    }

    private void validarAulaRequest(AulaRequest request) {
        if (request == null
                || request.titulo() == null || request.titulo().isBlank()
                || request.ordem() == null || request.ordem() < 0
                || request.conteudos() == null || request.conteudos().isEmpty()) {
            throw new BadRequestException(
                    "Informe título, ordem válida e ao menos um conteúdo para a aula.");
        }
        request.conteudos().forEach(this::validarConteudoRequest);
    }

    private void validarConteudoRequest(ConteudoRequest request) {
        if (request == null
                || request.titulo() == null || request.titulo().isBlank()
                || request.tipo() == null
                || request.ordem() == null || request.ordem() < 0
                || (request.duracaoSegundos() != null && request.duracaoSegundos() < 0)) {
            throw new BadRequestException(
                    "Informe título, tipo e ordem válida; a duração não pode ser negativa.");
        }
        validarUrlMaterial(request.urlMaterial());
    }

    private void validarOrdensDosConteudos(List<Conteudo> conteudos) {
        long ordensDistintas = conteudos.stream()
                .filter(conteudo -> conteudo != null)
                .map(conteudo -> conteudo.ordem)
                .distinct()
                .count();
        long conteudosNaoNulos = conteudos.stream().filter(conteudo -> conteudo != null).count();
        if (ordensDistintas != conteudosNaoNulos) {
            throw new BadRequestException("A ordem dos conteúdos deve ser única dentro da aula.");
        }
    }

    private void validarUrlMaterial(String urlMaterial) {
        if (urlMaterial == null) {
            return;
        }
        if (urlMaterial.isBlank()) {
            throw new BadRequestException("urlMaterial deve ser uma URL absoluta HTTP ou HTTPS.");
        }

        try {
            URI uri = URI.create(urlMaterial.trim());
            String protocolo = uri.getScheme();
            if (!uri.isAbsolute()
                    || uri.getHost() == null
                    || protocolo == null
                    || !(protocolo.equalsIgnoreCase("http") || protocolo.equalsIgnoreCase("https"))) {
                throw new BadRequestException("urlMaterial deve ser uma URL absoluta HTTP ou HTTPS.");
            }
            uri.toURL();
        } catch (IllegalArgumentException | MalformedURLException e) {
            throw new BadRequestException("urlMaterial deve ser uma URL absoluta HTTP ou HTTPS.");
        }
    }

    private Conteudo criarConteudo(ConteudoRequest request) {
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
        return conteudo;
    }

    // private void validarAulaPossuiVideo(Aula aula) {
    //     if (aula == null
    //             || aula.conteudos == null
    //             || aula.conteudos.stream().noneMatch(conteudo ->
    //                     conteudo != null && conteudo.tipo == Conteudo.Tipo.VIDEO)) {
    //         throw new BadRequestException("A aula deve possuir pelo menos um conteúdo do tipo VIDEO.");
    //     }
    // }
}
