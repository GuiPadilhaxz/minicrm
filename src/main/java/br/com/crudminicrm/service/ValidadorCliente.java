package br.com.crudminicrm.service;

public class ValidadorCliente {
    private ValidadorCliente() {

    }

    public static String limpar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    public static String somenteDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    public static boolean cpfValido(String cpf) {
        if (cpf == null || !cpf.matches("[0-9.\\-\\s]+")) {
            return false;
        }
        String d = somenteDigitos(cpf);
        if (d.length() != 11) {
            return false;
        }
        if (d.chars().distinct().count() == 1) {
            return false;
        }
        return digito(d, 9) == d.charAt(9) - '0'
                && digito(d, 10) == d.charAt(10) - '0';
    }

    private static int digito(String cpf, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (cpf.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    public static boolean emailValido(String email) {
        return email != null && email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    public static boolean telefoneValido(String telefone) {
        if (telefone == null || !telefone.matches("[0-9()\\-\\s]+")) {
            return false;
        }
        int tamanho = somenteDigitos(telefone).length();
        return tamanho == 10 || tamanho == 11;
    }
}