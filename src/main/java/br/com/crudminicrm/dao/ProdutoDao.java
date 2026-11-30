package br.com.crudminicrm.dao;

import br.com.crudminicrm.entities.Produto;
import br.com.crudminicrm.util.Conexao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProdutoDao {

    public static final String SELECT_BASE = "SELECT id_produto, nome_produto, descricao_produto, preco_produto, quantidade_estoque_produto FROM produto";

    public Produto converter(ResultSet rs) throws SQLException {
        return new Produto(
            rs.getInt("id_produto"),
            rs.getString("nome_produto"),
            rs.getString("descricao_produto"),
            rs.getBigDecimal("preco_produto"),
            rs.getInt("quantidade_estoque_produto"));
    }

    public void cadastrar(Produto produto) throws SQLException {
        String sql = "INSERT INTO produto (nome_produto, descricao_produto, preco_produto, quantidade_estoque_produto) VALUES (?, ?, ?, ?)";

        try (Connection conn = Conexao.getConexao();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)){
            ps.setString(1, produto.getNome());
            ps.setString(2, produto.getDescricao());
            ps.setBigDecimal(3, produto.getPreco());
            ps.setInt(4, produto.getQuantidadeEstoque());

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()){
                if (rs.next()) {
                    produto.setId(rs.getInt(1));
                }
            }
        }
    }

    public List<Produto> listarTodos() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY nome_produto";
        List<Produto> produtos = new ArrayList<>();

        try (Connection conn = Conexao.getConexao();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery()){
            while(rs.next()){
                produtos.add(converter(rs));
            }
        }
        return produtos;
    }

    public Optional<Produto> buscarPorId(Integer id) throws SQLException {
        String sql = SELECT_BASE + " WHERE id_produto = ?";

        try (Connection conn = Conexao.getConexao();
        PreparedStatement ps = conn.prepareStatement(sql)){
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()){
                if (rs.next()) {
                    return Optional.of(converter(rs));
                }
                return Optional.empty();
            }
        }
    }


    public List<Produto> buscarPorNome(String nome) throws SQLException {
        String sql = SELECT_BASE + " WHERE nome_produto LIKE ? ORDER BY nome_produto";
        List<Produto> produtos = new ArrayList<>();

        try(Connection conn = Conexao.getConexao();
        PreparedStatement ps = conn.prepareStatement(sql)){
            ps.setString(1, "%"+nome+"%");

            try (ResultSet rs = ps.executeQuery()){
                while (rs.next()){
                    produtos.add(converter(rs));
                }
            }
        }
        return produtos;
    }

    public boolean atualizar(Produto produto) throws SQLException {
        if (produto.getId() == null) {
            throw new IllegalArgumentException("Não é possivel atualizar um cliente não cadastrado");
        }
        String sql = "UPDATE produto SET nome_produto = ? , descricao_produto = ? , preco_produto = ?, quantidade_estoque_produto = ? WHERE id_produto = ?";

        try (Connection conn = Conexao.getConexao();
        PreparedStatement ps = conn.prepareStatement(sql)){
            ps.setString(1, produto.getNome());
            ps.setString(2, produto.getDescricao());
            ps.setBigDecimal(3, produto.getPreco());
            ps.setInt(4, produto.getQuantidadeEstoque());
            ps.setInt(5, produto.getId());
            return ps.executeUpdate() > 0;
        }

    }

    public boolean remover(Integer id) throws SQLException {
        String sql = "DELETE FROM produto WHERE id_produto = ?";

        try (Connection conn = Conexao.getConexao();
        PreparedStatement ps = conn.prepareStatement(sql)){
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
