package br.com.crudminicrm;

import br.com.crudminicrm.menu.Entrada;
import br.com.crudminicrm.menu.MenuCliente;
import br.com.crudminicrm.menu.MenuPrincipal;
import br.com.crudminicrm.menu.MenuProduto;
import br.com.crudminicrm.service.ClienteService;
import br.com.crudminicrm.service.ProdutoService;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Entrada entrada = new Entrada(new Scanner(System.in));

        MenuCliente menuCliente = new MenuCliente(new ClienteService(), entrada);
        MenuProduto menuProduto = new MenuProduto(new ProdutoService(), entrada);

        new MenuPrincipal(entrada, menuCliente, menuProduto).executar();
    }
}