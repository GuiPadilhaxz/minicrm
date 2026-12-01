package br.com.crudminicrm.menu;

import br.com.crudminicrm.entities.Produto;
import br.com.crudminicrm.exception.NegocioException;
import br.com.crudminicrm.service.ProdutoService;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class MenuProduto {

    private static final NumberFormat MOEDA =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private static final String FORMATO_LINHA = "%-4s %-30.30s %-34.34s %16s %8s%n";

    private final ProdutoService service;
    private final Entrada entrada;

    public MenuProduto(ProdutoService service, Entrada entrada) {
        this.service = service;
        this.entrada = entrada;
    }

    public void executar() {
        int opcao;
        do {
            mostrarMenu();
            opcao = entrada.lerInteiro("Escolha uma opção: ");
            try {
                switch (opcao) {
                    case 1 -> listar();
                    case 2 -> cadastrar();
                    case 3 -> buscarPorId();
                    case 4 -> buscarPorNome();
                    case 5 -> atualizar();
                    case 6 -> excluir();
                    case 0 -> System.out.println("Voltando ao menu principal.");
                    default -> System.out.println("Opção inválida.");
                }
            } catch (NegocioException e) {
                System.out.println("Erro: " + e.getMessage());
            }
        } while (opcao != 0);
    }

    private void mostrarMenu() {
        System.out.println();
        System.out.println("===== PRODUTOS =====");
        System.out.println("1 - Listar todos");
        System.out.println("2 - Cadastrar");
        System.out.println("3 - Buscar por id");
        System.out.println("4 - Buscar por nome");
        System.out.println("5 - Atualizar");
        System.out.println("6 - Excluir");
        System.out.println("0 - Voltar");
    }

    // ---------- opções ----------

    private void listar() throws NegocioException {
        imprimirLista(service.listar());
    }

    private void cadastrar() throws NegocioException {
        System.out.println("--- Novo produto ---");
        String nome = entrada.lerTexto("Nome: ");
        String descricao = entrada.lerTexto("Descrição: ");
        String preco = entrada.lerTexto("Preço (ex.: 19,90): ");
        int estoque = entrada.lerInteiro("Estoque inicial: ");

        Produto produto = service.cadastrar(nome, descricao, preco, estoque);
        System.out.println("Produto cadastrado com sucesso!");
        mostrar(produto);
    }

    private void buscarPorId() throws NegocioException {
        int id = entrada.lerInteiro("Id do produto: ");
        mostrar(service.buscarPorId(id));
    }

    private void buscarPorNome() throws NegocioException {
        String termo = entrada.lerTexto("Nome (ou parte dele): ");
        imprimirLista(service.buscarPorNome(termo));
    }

    private void atualizar() throws NegocioException {
        int id = entrada.lerInteiro("Id do produto a atualizar: ");
        Produto atual = service.buscarPorId(id);

        System.out.println("Aperte Enter sem digitar nada para manter o valor atual.");
        String nome = entrada.lerTextoOuManter("Nome", atual.getNome(), atual.getNome());
        String descricao = entrada.lerTextoOuManter("Descrição", atual.getDescricao(),
                atual.getDescricao());
        // Exibe em reais, mas devolve o preço em texto simples ("21.00"), que o Service aceita
        String preco = entrada.lerTextoOuManter("Preço", atual.getPreco().toPlainString(),
                formatarPreco(atual.getPreco()));
        int estoque = entrada.lerInteiroOuManter("Estoque", atual.getQuantidadeEstoque());

        Produto atualizado = service.atualizar(id, nome, descricao, preco, estoque);
        System.out.println("Produto atualizado com sucesso!");
        mostrar(atualizado);
    }

    private void excluir() throws NegocioException {
        int id = entrada.lerInteiro("Id do produto a excluir: ");
        mostrar(service.buscarPorId(id));

        if (entrada.confirmar("Tem certeza que deseja excluir? (s/n): ")) {
            service.remover(id);
            System.out.println("Produto excluído.");
        } else {
            System.out.println("Exclusão cancelada.");
        }
    }

    // ---------- exibição ----------

    private void imprimirLista(List<Produto> produtos) {
        if (produtos.isEmpty()) {
            System.out.println("Nenhum produto encontrado.");
            return;
        }
        imprimirCabecalho();
        produtos.forEach(this::imprimirLinha);
        System.out.println(produtos.size() + " produto(s).");
    }

    private void mostrar(Produto produto) {
        imprimirCabecalho();
        imprimirLinha(produto);
    }

    private void imprimirCabecalho() {
        System.out.printf(FORMATO_LINHA, "ID", "NOME", "DESCRIÇÃO", "PREÇO", "ESTOQUE");
        System.out.println("-".repeat(96));
    }

    private void imprimirLinha(Produto p) {
        System.out.printf(FORMATO_LINHA, p.getId(), p.getNome(), p.getDescricao(),
                formatarPreco(p.getPreco()), p.getQuantidadeEstoque());
    }

    // Só para exibir: o valor guardado continua sendo o BigDecimal
    private static String formatarPreco(BigDecimal preco) {
        return MOEDA.format(preco);
    }
}