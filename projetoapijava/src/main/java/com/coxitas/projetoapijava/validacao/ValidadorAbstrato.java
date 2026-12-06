package com.coxitas.projetoapijava.validacao;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Implementação base (Template Method): cuida da coleta dos erros e oferece
 * verificações reutilizáveis. As subclasses só implementam {@link #verificar}.
 */
public abstract class ValidadorAbstrato<T> implements Validador<T> {

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");

    @Override
    public final List<String> validar(T objeto) {
        List<String> erros = new ArrayList<>();
        if (objeto == null) {
            erros.add("objeto nulo");
            return erros;
        }
        verificar(objeto, erros);
        return erros;
    }

    /** Regras específicas de cada tipo. Adicione mensagens em {@code erros} quando algo estiver errado. */
    protected abstract void verificar(T objeto, List<String> erros);

    protected boolean obrigatorio(Object valor, String campo, List<String> erros) {
        if (valor == null || (valor instanceof String s && s.isBlank())) {
            erros.add(campo + " é obrigatório");
            return false;
        }
        return true;
    }

    protected void intervalo(Number valor, double min, double max, String campo, List<String> erros) {
        if (valor != null && (valor.doubleValue() < min || valor.doubleValue() > max)) {
            erros.add(campo + " deve estar entre " + formatar(min) + " e " + formatar(max) + " (valor: " + valor + ")");
        }
    }

    protected void ipv4(String valor, String campo, List<String> erros) {
        if (valor != null && !IPV4.matcher(valor).matches()) {
            erros.add(campo + " não é um IPv4 válido (valor: " + valor + ")");
        }
    }

    private static String formatar(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
