package br.com.crudminicrm.menu;

import br.com.crudminicrm.entities.Cliente;
import br.com.crudminicrm.exception.NegocioException;
import br.com.crudminicrm.service.ClienteService;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class MenuCliente {

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String FORMATO_LINHA = "%-4s %-28.28s %-14s %-30.30s %-15s %-16s%n";

    private final ClienteService service;
    private final Scanner entrada;

    public MenuCliente(ClienteService service, Scanner entrada) {
        this.service = service;
        this.entrada = entrada;
    }

    public void executar() {
        int opcao;
        do {
            mostrarMenu();
            opcao = lerInteiro("Escolha uma opção: ");
            try {
                switch (opcao) {
                    case 1 -> listar();
                    case 2 -> cadastrar();
                    case 3 -> buscarPorId();
                    case 4 -> buscarPorNome();
                    case 5 -> atualizar();
                    case 6 -> excluir();
                    case 0 -> System.out.println("Até logo!");
                    default -> System.out.println("Opção inválida.");
                }
            } catch (NegocioException e) {
                System.out.println("Erro: " + e.getMessage());
            }
        } while (opcao != 0);
    }

    private void mostrarMenu() {
        System.out.println();
        System.out.println("===== CLIENTES =====");
        System.out.println("1 - Listar todos");
        System.out.println("2 - Cadastrar");
        System.out.println("3 - Buscar por id");
        System.out.println("4 - Buscar por nome");
        System.out.println("5 - Atualizar");
        System.out.println("6 - Excluir");
        System.out.println("0 - Sair");
    }

    // ---------- opções ----------

    private void listar() throws NegocioException {
        imprimirLista(service.listar());
    }

    private void cadastrar() throws NegocioException {
        System.out.println("--- Novo cliente ---");
        String nome = lerTexto("Nome: ");
        String cpf = lerTexto("CPF: ");
        String email = lerTexto("E-mail: ");
        String telefone = lerTexto("Telefone (com DDD): ");

        Cliente cliente = service.cadastrar(nome, cpf, email, telefone);
        System.out.println("Cliente cadastrado com sucesso!");
        mostrar(cliente);
    }

    private void buscarPorId() throws NegocioException {
        int id = lerInteiro("Id do cliente: ");
        mostrar(service.buscarPorId(id));
    }

    private void buscarPorNome() throws NegocioException {
        String termo = lerTexto("Nome (ou parte dele): ");
        imprimirLista(service.buscarPorNome(termo));
    }

    private void atualizar() throws NegocioException {
        int id = lerInteiro("Id do cliente a atualizar: ");
        Cliente atual = service.buscarPorId(id);

        System.out.println("Aperte Enter sem digitar nada para manter o valor atual.");
        String nome = lerTextoOuManter("Nome", atual.getNome(), atual.getNome());
        String cpf = lerTextoOuManter("CPF", atual.getCpf(), formatarCpf(atual.getCpf()));
        String email = lerTextoOuManter("E-mail", atual.getEmail(), atual.getEmail());
        String telefone = lerTextoOuManter("Telefone", atual.getTelefone(),
                formatarTelefone(atual.getTelefone()));

        Cliente atualizado = service.atualizar(id, nome, cpf, email, telefone);
        System.out.println("Cliente atualizado com sucesso!");
        mostrar(atualizado);
    }

    private void excluir() throws NegocioException {
        int id = lerInteiro("Id do cliente a excluir: ");
        Cliente cliente = service.buscarPorId(id);
        mostrar(cliente);

        System.out.println("Obs.: pedidos deste cliente, se houver, serão mantidos sem cliente vinculado.");
        String resposta = lerTexto("Tem certeza que deseja excluir? (s/n): ").trim();
        if (resposta.equalsIgnoreCase("s") || resposta.equalsIgnoreCase("sim")) {
            service.excluir(id);
            System.out.println("Cliente excluído.");
        } else {
            System.out.println("Exclusão cancelada.");
        }
    }

    private String lerTexto(String pergunta) {
        System.out.print(pergunta);
        return entrada.nextLine();
    }

    private int lerInteiro(String pergunta) {
        while (true) {
            String texto = lerTexto(pergunta).trim();
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                System.out.println("Digite apenas números inteiros.");
            }
        }
    }

    private String lerTextoOuManter(String rotulo, String atual, String atualExibido) {
        String texto = lerTexto(rotulo + " [" + atualExibido + "]: ").trim();
        return texto.isEmpty() ? atual : texto;
    }

    private void imprimirLista(List<Cliente> clientes) {
        if (clientes.isEmpty()) {
            System.out.println("Nenhum cliente encontrado.");
            return;
        }
        imprimirCabecalho();
        clientes.forEach(this::imprimirLinha);
        System.out.println(clientes.size() + " cliente(s).");
    }

    private void mostrar(Cliente cliente) {
        imprimirCabecalho();
        imprimirLinha(cliente);
    }

    private void imprimirCabecalho() {
        System.out.printf(FORMATO_LINHA, "ID", "NOME", "CPF", "E-MAIL", "TELEFONE", "CADASTRO");
        System.out.println("-".repeat(112));
    }

    private void imprimirLinha(Cliente c) {
        String data = (c.getDataCadastro() == null) ? "-" : c.getDataCadastro().format(FORMATO_DATA);
        System.out.printf(FORMATO_LINHA, c.getId(), c.getNome(), formatarCpf(c.getCpf()),
                c.getEmail(), formatarTelefone(c.getTelefone()), data);
    }

    // Só para exibir: no banco, CPF e telefone ficam apenas com dígitos
    private static String formatarCpf(String d) {
        if (d == null || d.length() != 11) {
            return d;
        }
        return d.substring(0, 3) + "." + d.substring(3, 6) + "."
                + d.substring(6, 9) + "-" + d.substring(9);
    }

    private static String formatarTelefone(String d) {
        if (d == null) {
            return null;
        }
        if (d.length() == 11) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 7) + "-" + d.substring(7);
        }
        if (d.length() == 10) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 6) + "-" + d.substring(6);
        }
        return d;
    }
}