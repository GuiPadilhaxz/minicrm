package br.com.crudminicrm;

import br.com.crudminicrm.menu.MenuCliente;
import br.com.crudminicrm.service.ClienteService;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner entrada = new Scanner(System.in);
        new MenuCliente(new ClienteService(), entrada).executar();
    }
}