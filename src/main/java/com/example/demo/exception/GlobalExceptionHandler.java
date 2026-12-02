package com.example.demo.exception;

import com.example.demo.dto.ErroResponse;
import io.quarkus.security.ForbiddenException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

// Padroniza todas as respostas de erro no formato ErroResponse: { "status": ..., "error": "..." }.
// O 401 (sem login ou token inválido) continua sendo respondido pelo mecanismo de autenticação.
public class GlobalExceptionHandler {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionHandler.class);

    // Erros lançados pelos serviços: BadRequestException (400), ForbiddenException (403),
    // NotFoundException (404), ClientErrorException com 409, além dos erros do próprio framework
    // (rota inexistente, método não permitido, JSON malformado).
    @ServerExceptionMapper
    public Response webApplication(WebApplicationException e) {
        Response original = e.getResponse();
        int status = original == null ? 500 : original.getStatus();
        if (original != null && original.hasEntity()) {
            return original;
        }
        Response.ResponseBuilder resposta = Response.fromResponse(
                ErroResponse.resposta(status, mensagem(e.getMessage(), status)));
        if (original != null) {
            original.getHeaders().forEach((nome, valores) -> {
                if (!"Content-Type".equalsIgnoreCase(nome)) {
                    valores.forEach(valor -> resposta.header(nome, valor));
                }
            });
        }
        return resposta.build();
    }

    // @RolesAllowed com perfil errado
    @ServerExceptionMapper
    public Response semPermissao(ForbiddenException e) {
        return ErroResponse.resposta(Response.Status.FORBIDDEN, "Você não tem permissão para esta ação.");
    }

    @ServerExceptionMapper
    public Response argumentoInvalido(IllegalArgumentException e) {
        return ErroResponse.resposta(Response.Status.BAD_REQUEST, mensagem(e.getMessage(), 400));
    }

    // Qualquer erro inesperado: registra no log e não expõe detalhes internos
    @ServerExceptionMapper
    public Response inesperado(Exception e) {
        LOG.error("Erro inesperado na requisição", e);
        return ErroResponse.resposta(Response.Status.INTERNAL_SERVER_ERROR, "Erro interno no servidor.");
    }

    // Mensagens que vêm do próprio framework, em inglês (rota inexistente, exceções sem mensagem)
    private static final String ROTA_INEXISTENTE = "Unable to find matching target resource method";

    // Exceções sem mensagem própria (ex.: new NotFoundException()) trazem "HTTP 404 Not Found";
    // nesses casos, e nas mensagens do framework, usamos uma mensagem padrão em português.
    static String mensagem(String original, int status) {
        if (original != null && !original.isBlank()
                && !original.startsWith("HTTP ") && !original.equals(ROTA_INEXISTENTE)) {
            return original;
        }
        return switch (status) {
            case 400 -> "Requisição inválida.";
            case 401 -> "Autenticação necessária.";
            case 403 -> "Você não tem permissão para esta ação.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método não permitido para esta rota.";
            case 409 -> "Conflito com o estado atual do recurso.";
            case 415 -> "Tipo de conteúdo não suportado.";
            default -> status >= 500 ? "Erro interno no servidor." : "Erro na requisição.";
        };
    }
}
