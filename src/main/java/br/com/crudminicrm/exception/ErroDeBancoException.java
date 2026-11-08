package br.com.crudminicrm.exception;

public class ErroDeBancoException extends NegocioException {
    public ErroDeBancoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
