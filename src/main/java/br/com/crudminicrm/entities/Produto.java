package br.com.crudminicrm.entities;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class Produto {

    private static final BigDecimal PRECO_MAXIMO = new BigDecimal("99999999.99");

    private Integer id;
    private String nome;
    private String descricao;
    private BigDecimal preco;
    private int quantidadeEstoque;

    // Produto novo: ainda não tem id (o banco gera)
    public Produto(String nome, String descricao, BigDecimal preco, int quantidadeEstoque) {
        this(null, nome, descricao, preco, quantidadeEstoque);
    }

    // Produto vindo do banco: tem id
    public Produto(Integer id, String nome, String descricao,
                   BigDecimal preco, int quantidadeEstoque) {
        this.id = id;
        setNome(nome);
        setDescricao(descricao);
        setPreco(preco);
        setQuantidadeEstoque(quantidadeEstoque);
    }

    private static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório.");
        }
        return valor.trim();
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) {
        this.nome = obrigatorio(nome, "Nome");
    }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) {
        this.descricao = obrigatorio(descricao, "Descrição");
    }

    public BigDecimal getPreco() { return preco; }
    public void setPreco(BigDecimal preco) {
        if (preco == null) {
            throw new IllegalArgumentException("Preço é obrigatório.");
        }
        if (preco.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O preço não pode ser negativo.");
        }
        if (preco.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("O preço aceita no máximo 2 casas decimais.");
        }
        if (preco.compareTo(PRECO_MAXIMO) > 0) {
            throw new IllegalArgumentException("O preço máximo é R$ 99.999.999,99.");
        }
        this.preco = preco.setScale(2);
    }

    public int getQuantidadeEstoque() { return quantidadeEstoque; }
    public void setQuantidadeEstoque(int quantidadeEstoque) {
        if (quantidadeEstoque < 0) {
            throw new IllegalArgumentException("O estoque não pode ser negativo.");
        }
        this.quantidadeEstoque = quantidadeEstoque;
    }

    @Override
    public String toString() {
        NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        return "Produto [id=" + id + ", nome=" + nome + ", descricao=" + descricao
                + ", preco=" + moeda.format(preco) + ", estoque=" + quantidadeEstoque + "]";
    }
}