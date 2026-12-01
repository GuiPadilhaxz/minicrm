// ProdutoEmUsoException.java
package br.com.crudminicrm.exception;

public class ProdutoEmUsoException extends NegocioException {
    public ProdutoEmUsoException(String mensagem) {
        super(mensagem);
    }
}