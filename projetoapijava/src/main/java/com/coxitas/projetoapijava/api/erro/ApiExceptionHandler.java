package com.coxitas.projetoapijava.api.erro;

import com.coxitas.projetoapijava.exception.ValidacaoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Converte exceções em respostas HTTP com o código adequado e corpo ProblemDetail (RFC 9457),
 * com mensagens traduzidas conforme o cabeçalho Accept-Language (ou o parâmetro ?lang=).
 * <pre>
 * 400 dados/parâmetros inválidos   401 não autenticado   403 sem permissão
 * 404 não encontrado               405 método não suportado
 * 409 conflito (duplicado)         415 tipo de conteúdo não suportado   500 erro inesperado
 * </pre>
 * 401 e 403 são gerados pelo Spring Security (ver {@code ProblemaSegurancaHandler}).
 * As exceções padrão do Spring MVC (JSON ilegível, tipo de parâmetro inválido, rota inexistente, 405...)
 * são tratadas pela classe-mãe; os textos delas também estão em messages.properties.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final Mensagens mensagens;

    public ApiExceptionHandler(Mensagens mensagens) {
        this.mensagens = mensagens;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> tratarApi(ApiException e) {
        return ResponseEntity.status(e.getStatus())
                .body(problema(e.getStatus(), e.getChave(), mensagens.get(e.getChave(), e.getArgumentos())));
    }

    /** Regra de negócio do domínio (validador do Projeto 1) violada. */
    @ExceptionHandler(ValidacaoException.class)
    public ResponseEntity<ProblemDetail> tratarValidacaoDominio(ValidacaoException e) {
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "erro.validacao", mensagens.get("erro.validacao"));
        p.setProperty("erros", e.getErros().stream().map(m -> Map.of("campo", "", "mensagem", m)).toList());
        return ResponseEntity.badRequest().body(p);
    }

    /** Violação de restrição do banco (ex.: mesmo registro gravado em paralelo). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> tratarIntegridade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(problema(HttpStatus.CONFLICT, "erro.integridade", mensagens.get("erro.integridade")));
    }

    /** Usuário ou senha errados no login. Mesma mensagem nos dois casos, para não revelar quais usuários existem. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> tratarLogin(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(problema(HttpStatus.UNAUTHORIZED, "erro.login.invalido", mensagens.get("erro.login.invalido")));
    }

    /** Qualquer erro não previsto: 500 sem expor detalhes internos ao cliente (o stack trace vai para o log). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarInesperado(Exception e) {
        log.error("Erro inesperado na API", e);
        return ResponseEntity.internalServerError()
                .body(problema(HttpStatus.INTERNAL_SERVER_ERROR, "erro.interno", mensagens.get("erro.interno")));
    }

    /** Bean Validation do corpo (@Valid) ou erro de conversão dos filtros: lista cada campo inválido. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "erro.validacao", mensagens.get("erro.validacao"));
        List<Map<String, String>> erros = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of("campo", fe.getField(),
                        "mensagem", getMessageSource() != null
                                ? getMessageSource().getMessage(fe, LocaleContextHolder.getLocale())
                                : String.valueOf(fe.getDefaultMessage())))
                .toList();
        p.setProperty("erros", erros);
        return handleExceptionInternal(ex, p, headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Padroniza também as respostas das exceções do Spring MVC (título traduzido, código e timestamp). */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        if (body == null && ex instanceof ErrorResponse erro) {
            // exceções padrão do Spring: monta o ProblemDetail já com o detalhe traduzido (problemDetail.* nos messages)
            body = erro.updateAndGetBody(getMessageSource(), LocaleContextHolder.getLocale());
        }
        if (body instanceof ProblemDetail p) {
            p.setTitle(mensagens.get("erro.titulo." + statusCode.value()));
            if (p.getProperties() == null || !p.getProperties().containsKey("codigo")) {
                p.setProperty("codigo", "erro.http." + statusCode.value());
                p.setProperty("timestamp", OffsetDateTime.now().toString());
            }
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private ProblemDetail problema(HttpStatusCode status, String codigo, String detalhe) {
        return Problemas.criar(mensagens, LocaleContextHolder.getLocale(), status, codigo, detalhe);
    }
}
