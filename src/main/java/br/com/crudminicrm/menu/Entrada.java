package br.com.crudminicrm.menu;

import java.util.Scanner;

// Leitura do teclado compartilhada pelos menus. Existe um Scanner só no programa.
public class Entrada {

    private final Scanner scanner;

    public Entrada(Scanner scanner) {
        this.scanner = scanner;
    }

    public String lerTexto(String pergunta) {
        System.out.print(pergunta);
        return scanner.nextLine();
    }

    public int lerInteiro(String pergunta) {
        while (true) {
            String texto = lerTexto(pergunta).trim();
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                System.out.println("Digite apenas números inteiros.");
            }
        }
    }

    // Enter sem digitar nada mantém o valor atual
    public String lerTextoOuManter(String rotulo, String atual, String atualExibido) {
        String texto = lerTexto(rotulo + " [" + atualExibido + "]: ").trim();
        return texto.isEmpty() ? atual : texto;
    }

    public int lerInteiroOuManter(String rotulo, int atual) {
        while (true) {
            String texto = lerTexto(rotulo + " [" + atual + "]: ").trim();
            if (texto.isEmpty()) {
                return atual;
            }
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                System.out.println("Digite apenas números inteiros.");
            }
        }
    }

    // Só "s" ou "sim" confirmam; qualquer outra resposta conta como "não"
    public boolean confirmar(String pergunta) {
        String resposta = lerTexto(pergunta).trim();
        return resposta.equalsIgnoreCase("s") || resposta.equalsIgnoreCase("sim");
    }
}