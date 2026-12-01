package br.com.crudminicrm.service;

import br.com.crudminicrm.exception.DadosInvalidosException;

import java.math.BigDecimal;

public class ValidadorProduto {

    private static final String MENSAGEM_PRECO =
            "Preço inválido. Use apenas números, com vírgula ou ponto antes dos centavos (ex.: 19,90).";

    private ValidadorProduto() {
    }

    public static String limpar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    // Converte o preço digitado ("19,90", "19.9", "19", "R$ 19,90") em BigDecimal
    public static BigDecimal converterPreco(String texto) throws DadosInvalidosException {
        String t = limpar(texto == null ? null : texto.replace('\u00A0', ' '));
        t = t.replaceFirst("(?i)^R\\$\\s*", "");

        if (!t.matches("\\d+([.,]\\d{1,2})?")) {
            throw new DadosInvalidosException(MENSAGEM_PRECO);
        }
        return new BigDecimal(t.replace(',', '.'));
    }
}