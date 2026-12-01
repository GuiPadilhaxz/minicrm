// ProdutoNaoEncontradoException.java
package br.com.crudminicrm.exception;

public class ProdutoNaoEncontradoException extends NegocioException {
    public ProdutoNaoEncontradoException(int id) {
        super("Produto não encontrado (id " + id + ").");
    }
}