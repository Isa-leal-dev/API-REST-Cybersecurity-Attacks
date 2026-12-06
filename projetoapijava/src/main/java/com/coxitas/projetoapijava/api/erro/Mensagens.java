package com.coxitas.projetoapijava.api.erro;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Atalho para buscar mensagens traduzidas (Java i18n via {@link MessageSource}). */
@Component
public class Mensagens {

    private final MessageSource messageSource;

    public Mensagens(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /** Mensagem no idioma da requisição atual. */
    public String get(String chave, Object... argumentos) {
        return get(LocaleContextHolder.getLocale(), chave, argumentos);
    }

    public String get(Locale locale, String chave, Object... argumentos) {
        return messageSource.getMessage(chave, argumentos, chave, locale);
    }
}
