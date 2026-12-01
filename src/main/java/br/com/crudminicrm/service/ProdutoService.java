package br.com.crudminicrm.service;

import br.com.crudminicrm.dao.ProdutoDao;
import br.com.crudminicrm.entities.Produto;
import br.com.crudminicrm.exception.DadosInvalidosException;
import br.com.crudminicrm.exception.ErroDeBancoException;
import br.com.crudminicrm.exception.NegocioException;
import br.com.crudminicrm.exception.ProdutoDuplicadoException;
import br.com.crudminicrm.exception.ProdutoEmUsoException;
import br.com.crudminicrm.exception.ProdutoNaoEncontradoException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ProdutoService {

    private static final int MAX_NOME = 100;
    private static final int MAX_DESCRICAO = 255;
    private static final int ERRO_DUPLICIDADE = 1062;
    private static final int ERRO_EM_USO = 1451;

    private final ProdutoDao dao;

    public ProdutoService() {
        this(new ProdutoDao());
    }

    public ProdutoService(ProdutoDao dao) {
        this.dao = dao;
    }

    public Produto cadastrar(String nome, String descricao, String preco, int estoque)
            throws NegocioException {
        Produto produto = montar(null, nome, descricao, preco, estoque);
        try {
            dao.cadastrar(produto);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        return buscarPorId(produto.getId());
    }

    public Produto atualizar(int id, String nome, String descricao, String preco, int estoque)
            throws NegocioException {
        Produto produto = montar(id, nome, descricao, preco, estoque);
        boolean atualizou;
        try {
            atualizou = dao.atualizar(produto);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        if (!atualizou) {
            throw new ProdutoNaoEncontradoException(id);
        }
        return buscarPorId(id);
    }

    public void remover(int id) throws NegocioException {
        boolean removeu;
        try {
            removeu = dao.remover(id);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        if (!removeu) {
            throw new ProdutoNaoEncontradoException(id);
        }
    }

    public Produto buscarPorId(int id) throws NegocioException {
        try {
            return dao.buscarPorId(id)
                    .orElseThrow(() -> new ProdutoNaoEncontradoException(id));
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    public List<Produto> listar() throws NegocioException {
        try {
            return dao.listarTodos();
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    public List<Produto> buscarPorNome(String nome) throws NegocioException {
        String termo = ValidadorProduto.limpar(nome);
        if (termo.isEmpty()) {
            throw new DadosInvalidosException("Informe o nome (ou parte dele) para buscar.");
        }
        try {
            return dao.buscarPorNome(termo);
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    // Valida, converte e monta o Produto. Nada disso depende do banco.
    private Produto montar(Integer id, String nome, String descricao, String preco, int estoque)
            throws DadosInvalidosException {

        String nomeLimpo = ValidadorProduto.limpar(nome);
        if (nomeLimpo.length() > MAX_NOME) {
            throw new DadosInvalidosException(
                    "O nome pode ter no máximo " + MAX_NOME + " caracteres.");
        }

        String descricaoLimpa = ValidadorProduto.limpar(descricao);
        if (descricaoLimpa.length() > MAX_DESCRICAO) {
            throw new DadosInvalidosException(
                    "A descrição pode ter no máximo " + MAX_DESCRICAO + " caracteres.");
        }

        BigDecimal valor = ValidadorProduto.converterPreco(preco);

        try {
            // O Produto confere o resto: obrigatórios, negativo, casas decimais e máximo
            return new Produto(id, nomeLimpo, descricaoLimpa, valor, estoque);
        } catch (IllegalArgumentException e) {
            throw new DadosInvalidosException(e.getMessage());
        }
    }

    // Transforma a SQLException técnica em uma exceção com mensagem para o usuário
    private NegocioException traduzir(SQLException e) {
        String detalhe = e.getMessage() == null ? "" : e.getMessage();

        if (e.getErrorCode() == ERRO_DUPLICIDADE) {
            if (detalhe.contains("uk_produto_nome")) {
                return new ProdutoDuplicadoException("Já existe um produto com este nome.");
            }
            return new ProdutoDuplicadoException("Já existe um produto com estes dados.");
        }
        if (e.getErrorCode() == ERRO_EM_USO) {
            return new ProdutoEmUsoException(
                    "Este produto já foi vendido e não pode ser excluído.");
        }
        return new ErroDeBancoException(
                "Não foi possível concluir a operação no banco de dados. Tente novamente.", e);
    }
}