package br.com.crudminicrm;

import br.com.crudminicrm.dao.ProdutoDao;
import br.com.crudminicrm.entities.Produto;
import br.com.crudminicrm.util.Conexao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class VerificaProdutoDao {

    private static final String M = "XQ" + (System.currentTimeMillis() % 1_000_000);
    private static int aprovados = 0;
    private static int reprovados = 0;
    private static int pedidoTesteId = -1;

    @FunctionalInterface
    private interface AcaoSql {
        void executar() throws SQLException;
    }

    public static void main(String[] args) throws SQLException {
        ProdutoDao dao = new ProdutoDao();
        try {
            Produto azul = new Produto(M + " Camiseta Azul", "Camiseta azul de algodão",
                    new BigDecimal("19.90"), 10);
            Produto preta = new Produto(M + " Camiseta Preta", "Camiseta preta",
                    new BigDecimal("24.50"), 5);
            Produto bone = new Produto(M + " Boné Azul", "Boné azul ajustável",
                    new BigDecimal("30.00"), 8);
            dao.cadastrar(azul);
            dao.cadastrar(preta);
            dao.cadastrar(bone);

            // ---------- cadastrar ----------
            verificar("1. cadastrar devolve o id para os 3 produtos",
                    azul.getId() != null && preta.getId() != null && bone.getId() != null);

            Produto lido = dao.buscarPorId(azul.getId()).orElseThrow();
            verificar("2. o produto é lido do banco com preço exato e estoque (" + lido.getPreco() + ")",
                    lido.getNome().equals(azul.getNome())
                            && lido.getPreco().compareTo(new BigDecimal("19.90")) == 0
                            && lido.getQuantidadeEstoque() == 10);

            esperaErroSql("3. nome repetido, só com maiúsculas diferentes", 1062,
                    () -> dao.cadastrar(new Produto(M.toLowerCase() + " camiseta azul",
                            "x", BigDecimal.ONE, 1)));
            esperaErroSql("4. nome repetido, só com acento diferente", 1062,
                    () -> dao.cadastrar(new Produto(M + " Bone Azul", "x", BigDecimal.ONE, 1)));

            // ---------- listar e buscar ----------
            var todos = dao.listarTodos();
            verificar("5. listarTodos inclui os 3 produtos criados",
                    todos.stream().filter(p -> p.getNome().startsWith(M)).count() == 3);
            verificar("6. buscarPorId de id inexistente devolve vazio",
                    dao.buscarPorId(Integer.MAX_VALUE).isEmpty());
            verificar("7. busca pelo marcador acha os 3",
                    dao.buscarPorNome(M).size() == 3);
            verificar("8. busca 'Camiseta' (com o marcador) acha 2",
                    dao.buscarPorNome(M + " Camiseta").size() == 2);
            verificar("9. busca ignora acento ('Bone' acha 'Boné')",
                    dao.buscarPorNome(M + " Bone").size() == 1);
            verificar("10. busca ignora maiúsculas e minúsculas",
                    dao.buscarPorNome(M.toLowerCase()).size() == 3);
            var vazia = dao.buscarPorNome("xyz" + M);
            verificar("11. busca sem resultado devolve lista vazia (não null)",
                    vazia != null && vazia.isEmpty());

            // ---------- atualizar ----------
            Map<Integer, String> antes = foto(dao);
            preta.setPreco(new BigDecimal("26.00"));
            preta.setQuantidadeEstoque(7);
            preta.setDescricao("Camiseta preta lisa");
            boolean atualizou = dao.atualizar(preta);
            Produto relido = dao.buscarPorId(preta.getId()).orElseThrow();
            verificar("12. atualizar devolve true e grava os novos valores",
                    atualizou
                            && relido.getPreco().compareTo(new BigDecimal("26.00")) == 0
                            && relido.getQuantidadeEstoque() == 7
                            && relido.getDescricao().equals("Camiseta preta lisa"));

            Map<Integer, String> depois = foto(dao);
            long mudaram = depois.entrySet().stream()
                    .filter(e -> antes.containsKey(e.getKey())
                            && !e.getValue().equals(antes.get(e.getKey())))
                    .count();
            verificar("13. só uma linha mudou na tabela inteira (mudaram=" + mudaram + ")",
                    mudaram == 1);

            Produto fantasma = new Produto(Integer.MAX_VALUE, "Fantasma " + M, "x", BigDecimal.ONE, 1);
            verificar("14. atualizar id inexistente devolve false", !dao.atualizar(fantasma));

            String nomeOriginal = preta.getNome();
            preta.setNome(azul.getNome());
            esperaErroSql("15. atualizar para o nome de outro produto", 1062,
                    () -> dao.atualizar(preta));
            preta.setNome(nomeOriginal);
            verificar("16. o produto mantém o nome original após a recusa",
                    dao.buscarPorId(preta.getId()).orElseThrow().getNome().equals(nomeOriginal));

            try {
                dao.atualizar(new Produto("Sem id " + M, "x", BigDecimal.ONE, 1));
                verificar("17. atualizar produto sem id é recusado", false);
            } catch (IllegalArgumentException e) {
                verificar("17. atualizar produto sem id é recusado", true);
            }

            // ---------- excluir ----------
            Produto descartavel = new Produto(M + " Descartavel", "x", BigDecimal.ONE, 1);
            dao.cadastrar(descartavel);
            int totalAntes = dao.listarTodos().size();
            verificar("18. excluir devolve true e o produto some",
                    dao.remover(descartavel.getId())
                            && dao.buscarPorId(descartavel.getId()).isEmpty());
            int totalDepois = dao.listarTodos().size();
            verificar("19. só uma linha sumiu da tabela inteira (antes=" + totalAntes
                    + ", depois=" + totalDepois + ")", totalDepois == totalAntes - 1);
            verificar("20. excluir de novo o mesmo id devolve false",
                    !dao.remover(descartavel.getId()));
            verificar("21. excluir id inexistente devolve false",
                    !dao.remover(Integer.MAX_VALUE));

            // ---------- produto já vendido (ON DELETE RESTRICT) ----------
            pedidoTesteId = inserirPedidoComItem(bone.getId());
            esperaErroSql("22. excluir produto já vendido é recusado pelo banco", 1451,
                    () -> dao.remover(bone.getId()));
            Optional<Produto> aindaExiste = dao.buscarPorId(bone.getId());
            verificar("23. o produto vendido continua no banco", aindaExiste.isPresent());

            // ---------- conexões ----------
            int conexoesAntes = conexoesAbertas();
            for (int i = 0; i < 10; i++) {
                dao.listarTodos();
                dao.buscarPorId(azul.getId());
                dao.buscarPorNome(M);
                dao.atualizar(azul);
                try {
                    dao.remover(bone.getId());   // falha de propósito (produto vendido)
                } catch (SQLException ignorada) {
                    // esperado
                }
            }
            int conexoesDepois = conexoesAbertas();
            verificar("24. conexões não vazam, nem nas operações que falham (antes="
                            + conexoesAntes + ", depois=" + conexoesDepois + ")",
                    conexoesDepois <= conexoesAntes);
        } finally {
            limpar();
        }
        System.out.println("\nAprovados: " + aprovados + " | Reprovados: " + reprovados);
    }

    private static void esperaErroSql(String nome, int codigo, AcaoSql acao) {
        try {
            acao.executar();
            verificar(nome + " (nenhuma exceção foi lançada)", false);
        } catch (SQLException e) {
            verificar(nome + " (código " + e.getErrorCode() + ")", e.getErrorCode() == codigo);
        }
    }

    // "Foto" da tabela inteira: id -> dados, para comparar antes e depois
    private static Map<Integer, String> foto(ProdutoDao dao) throws SQLException {
        Map<Integer, String> mapa = new HashMap<>();
        for (Produto p : dao.listarTodos()) {
            mapa.put(p.getId(), p.getNome() + "|" + p.getDescricao() + "|"
                    + p.getPreco().toPlainString() + "|" + p.getQuantidadeEstoque());
        }
        return mapa;
    }

    // Cria um pedido e um item por SQL direto (pedido e item ainda não têm DAO)
    private static int inserirPedidoComItem(int idProduto) throws SQLException {
        try (Connection c = Conexao.getConexao()) {
            int idPedido;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO pedido (id_cliente) VALUES (NULL)", Statement.RETURN_GENERATED_KEYS)) {
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    idPedido = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO item_pedido (id_pedido, id_produto, quantidade_item, "
                            + "preco_unitario_item) VALUES (?, ?, 1, 10.00)")) {
                ps.setInt(1, idPedido);
                ps.setInt(2, idProduto);
                ps.executeUpdate();
            }
            return idPedido;
        }
    }

    private static void verificar(String nome, boolean ok) {
        if (ok) aprovados++; else reprovados++;
        System.out.println((ok ? "[OK]    " : "[FALHA] ") + nome);
    }

    private static int conexoesAbertas() throws SQLException {
        try (Connection c = Conexao.getConexao();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SHOW STATUS LIKE 'Threads_connected'")) {
            rs.next();
            return rs.getInt(2);
        }
    }

    // Ordem importa: item e pedido primeiro, depois os produtos de teste
    private static void limpar() throws SQLException {
        try (Connection c = Conexao.getConexao()) {
            if (pedidoTesteId > 0) {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM item_pedido WHERE id_pedido = ?")) {
                    ps.setInt(1, pedidoTesteId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM pedido WHERE id_pedido = ?")) {
                    ps.setInt(1, pedidoTesteId);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM produto WHERE nome_produto LIKE ?")) {
                ps.setString(1, M + "%");
                System.out.println("Limpeza: " + ps.executeUpdate() + " produtos de teste removidos.");
            }
        }
    }
}