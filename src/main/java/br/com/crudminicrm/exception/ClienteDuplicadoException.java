package br.com.crudminicrm.exception;

public class ClienteDuplicadoException extends NegocioException {
    public ClienteDuplicadoException(String mensagem) {
        super(mensagem);
    }
}
