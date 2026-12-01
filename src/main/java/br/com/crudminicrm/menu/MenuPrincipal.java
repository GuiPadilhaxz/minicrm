package br.com.crudminicrm.menu;

public class MenuPrincipal {

    private final Entrada entrada;
    private final MenuCliente menuCliente;
    private final MenuProduto menuProduto;

    public MenuPrincipal(Entrada entrada, MenuCliente menuCliente, MenuProduto menuProduto) {
        this.entrada = entrada;
        this.menuCliente = menuCliente;
        this.menuProduto = menuProduto;
    }

    public void executar() {
        int opcao;
        do {
            System.out.println();
            System.out.println("===== MINICRM =====");
            System.out.println("1 - Clientes");
            System.out.println("2 - Produtos");
            System.out.println("0 - Sair");
            opcao = entrada.lerInteiro("Escolha uma opção: ");

            switch (opcao) {
                case 1 -> menuCliente.executar();
                case 2 -> menuProduto.executar();
                case 0 -> System.out.println("Até logo!");
                default -> System.out.println("Opção inválida.");
            }
        } while (opcao != 0);
    }
}