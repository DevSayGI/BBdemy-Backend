package com.example.demo.service;

import com.example.demo.dto.ConteudoRequest;
import com.example.demo.model.Conteudo;
import com.example.demo.repository.ConteudoRepository;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import org.bson.types.ObjectId;

@ApplicationScoped
public class ConteudoService {

    private static final Set<String> EXTENSOES_VIDEO = Set.of(
            "3gp", "avi", "m4v", "mkv", "mov", "mp4", "mpeg", "mpg", "ogv", "webm", "m3u8");
    private static final Set<String> HOSTS_VIDEO = Set.of("youtube.com", "youtu.be", "vimeo.com");

    @Inject
    ConteudoRepository conteudoRepository;

    @Inject
    CursoRepository cursoRepository;

    public Conteudo criar(String courseId, ConteudoRequest request) {
        ObjectId cursoId = converterCursoId(courseId);

        if (cursoRepository.findById(cursoId) == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        validarRequisicao(request);
        validarUrlMaterial(request.urlMaterial());
        validarPresencaDeVideo(request);

        if (conteudoRepository.count("cursoId = ?1 and ordem = ?2", cursoId, request.ordem()) > 0) {
            throw new BadRequestException("Já existe uma aula com essa ordem neste curso.");
        }

        Conteudo conteudo = new Conteudo();
        conteudo.cursoId = cursoId;
        conteudo.titulo = request.titulo().trim();
        conteudo.tipo = request.tipo();
        conteudo.ordem = request.ordem();
        conteudo.urlMaterial = request.urlMaterial();
        conteudo.duracaoSegundos = request.duracaoSegundos() == null ? 0 : request.duracaoSegundos();
        conteudo.resumo = request.resumo();
        conteudo.embedding = request.embedding();
        conteudo.dataCriacao = Instant.now();

        conteudoRepository.persist(conteudo);
        return conteudo;
    }

    private ObjectId converterCursoId(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        return new ObjectId(courseId);
    }

    private void validarRequisicao(ConteudoRequest request) {
        if (request == null
                || request.titulo() == null || request.titulo().isBlank()
                || request.tipo() == null
                || request.ordem() == null || request.ordem() < 0
                || (request.duracaoSegundos() != null && request.duracaoSegundos() < 0)) {
            throw new BadRequestException(
                    "Informe título, tipo e ordem válida; a duração não pode ser negativa.");
        }
    }

    private void validarPresencaDeVideo(ConteudoRequest request) {
        if (request.tipo() != Conteudo.Tipo.VIDEO && !urlMaterialEhVideo(request.urlMaterial())) {
            throw new BadRequestException(
                    "A aula deve ser do tipo VIDEO ou possuir uma URL de material de vídeo.");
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

    private boolean urlMaterialEhVideo(String urlMaterial) {
        if (urlMaterial == null || urlMaterial.isBlank()) {
            return false;
        }

        try {
            URI uri = URI.create(urlMaterial.trim());
            URL url = uri.toURL();
            String host = uri.getHost();
            if (host != null && url.getProtocol().matches("(?i)https?")) {
                String normalizedHost = host.toLowerCase(Locale.ROOT);
                if (HOSTS_VIDEO.stream().anyMatch(dominio ->
                        normalizedHost.equals(dominio) || normalizedHost.endsWith("." + dominio))) {
                    return caminhoDeVideoDoProvedor(normalizedHost, uri);
                }
            }

            String caminho = uri.getPath();
            if (caminho == null) {
                return false;
            }
            int ponto = caminho.lastIndexOf('.');
            return ponto >= 0
                    && EXTENSOES_VIDEO.contains(caminho.substring(ponto + 1).toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException | MalformedURLException e) {
            return false;
        }
    }

    private boolean caminhoDeVideoDoProvedor(String host, URI uri) {
        String caminho = uri.getPath();
        if (host.equals("youtu.be")) {
            return caminho != null && caminho.length() > 1;
        }
        if (host.equals("youtube.com") || host.endsWith(".youtube.com")) {
            return ("/watch".equals(caminho) && uri.getQuery() != null
                    && uri.getQuery().matches(".*(?:^|&)v=[^&]+.*"))
                    || (caminho != null && caminho.matches("/(?:embed|shorts)/[^/]+/?"));
        }
        return caminho != null && caminho.matches("/\\d+/?");
    }
}
