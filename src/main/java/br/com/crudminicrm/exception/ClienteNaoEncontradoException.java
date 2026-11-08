package br.com.crudminicrm.exception;

public class ClienteNaoEncontradoException extends NegocioException {
    public ClienteNaoEncontradoException(int id) {
        super("Cliente não encontrado (id " + id + ").");
    }
}
