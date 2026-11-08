package br.com.crudminicrm.exception;

public class DadosInvalidosException extends NegocioException{
    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
