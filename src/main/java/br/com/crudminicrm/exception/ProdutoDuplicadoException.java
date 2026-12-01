// ProdutoDuplicadoException.java
package br.com.crudminicrm.exception;

public class ProdutoDuplicadoException extends NegocioException {
    public ProdutoDuplicadoException(String mensagem) {
        super(mensagem);
    }
}