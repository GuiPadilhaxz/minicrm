package br.com.crudminicrm;

import br.com.crudminicrm.entities.Produto;
import br.com.crudminicrm.exception.DadosInvalidosException;
import br.com.crudminicrm.exception.NegocioException;
import br.com.crudminicrm.exception.ProdutoDuplicadoException;
import br.com.crudminicrm.exception.ProdutoEmUsoException;
import br.com.crudminicrm.exception.ProdutoNaoEncontradoException;
import br.com.crudminicrm.service.ProdutoService;
import br.com.crudminicrm.service.ValidadorProduto;
import br.com.crudminicrm.util.Conexao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class VerificaProdutoService {

    private static final String M = "XQ" + (System.currentTimeMillis() % 1_000_000);
    private static int numero = 0;
    private static int aprovados = 0;
    private static int reprovados = 0;
    private static boolean vazouTexto = false;
    private static int pedidoTesteId = -1;

    @FunctionalInterface
    private interface Acao {
        void executar() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        verificarConversaoDePreco();

        ProdutoService service = new ProdutoService();
        try {
            // ---------- cadastro e normalização ----------
            Produto a = service.cadastrar("  " + M + " Teste A  ", "Descrição A", "19,90", 10);
            verificar("cadastrar devolve produto com id", a.getId() != null);
            verificar("nome é aparado", a.getNome().equals(M + " Teste A"));
            verificar("preço '19,90' gravado exato (" + a.getPreco() + ")",
                    a.getPreco().compareTo(new BigDecimal("19.90")) == 0);
            verificar("estoque gravado", a.getQuantidadeEstoque() == 10);

            // ---------- duplicidade ----------
            esperaErro("nome repetido, só com maiúsculas diferentes",
                    ProdutoDuplicadoException.class, "nome",
                    () -> service.cadastrar((M + " Teste A").toLowerCase(), "x", "1", 1));
            esperaErro("nome repetido, só com acento diferente",
                    ProdutoDuplicadoException.class, "nome",
                    () -> service.cadastrar(M + " Téste A", "x", "1", 1));

            // ---------- dados inválidos ----------
            esperaErro("nome vazio", DadosInvalidosException.class, "Nome",
                    () -> service.cadastrar("   ", "x", "1", 1));
            esperaErro("nome com 101 caracteres", DadosInvalidosException.class, "nome pode ter",
                    () -> service.cadastrar("N".repeat(101), "x", "1", 1));
            esperaErro("descrição vazia", DadosInvalidosException.class, "Descrição",
                    () -> service.cadastrar(M + " P", "  ", "1", 1));
            esperaErro("descrição com 256 caracteres", DadosInvalidosException.class,
                    "descrição pode ter",
                    () -> service.cadastrar(M + " P", "D".repeat(256), "1", 1));
            esperaErro("preço com texto", DadosInvalidosException.class, "Preço inválido",
                    () -> service.cadastrar(M + " P", "x", "abc", 1));
            esperaErro("preço acima do máximo", DadosInvalidosException.class, "máximo",
                    () -> service.cadastrar(M + " P", "x", "100000000,00", 1));
            esperaErro("estoque negativo", DadosInvalidosException.class, "estoque",
                    () -> service.cadastrar(M + " P", "x", "1", -1));

            // ---------- atualização ----------
            Produto b = service.cadastrar(M + " Teste B", "Descrição B", "24,50", 5);
            Produto novo = service.atualizar(a.getId(), M + " Teste A Editado",
                    "Nova descrição", "21,00", 7);
            verificar("atualizar altera os dados",
                    novo.getNome().equals(M + " Teste A Editado")
                            && novo.getDescricao().equals("Nova descrição")
                            && novo.getPreco().compareTo(new BigDecimal("21.00")) == 0
                            && novo.getQuantidadeEstoque() == 7);
            esperaErro("atualizar para o nome de outro produto",
                    ProdutoDuplicadoException.class, "nome",
                    () -> service.atualizar(a.getId(), b.getNome(), "x", "1", 1));
            verificar("o produto mantém o nome após a recusa",
                    service.buscarPorId(a.getId()).getNome().equals(M + " Teste A Editado"));
            esperaErro("atualizar com preço inválido", DadosInvalidosException.class,
                    "Preço inválido",
                    () -> service.atualizar(a.getId(), M + " X", "x", "abc", 1));
            esperaErro("atualizar id inexistente", ProdutoNaoEncontradoException.class,
                    "não encontrado",
                    () -> service.atualizar(Integer.MAX_VALUE, M + " Fantasma", "x", "1", 1));

            // ---------- exclusão ----------
            Produto c = service.cadastrar(M + " Descartavel", "x", "1", 1);
            service.remover(c.getId());
            esperaErro("produto excluído não é mais encontrado",
                    ProdutoNaoEncontradoException.class, "não encontrado",
                    () -> service.buscarPorId(c.getId()));
            esperaErro("excluir de novo o mesmo id", ProdutoNaoEncontradoException.class,
                    "não encontrado", () -> service.remover(c.getId()));
            esperaErro("excluir id inexistente", ProdutoNaoEncontradoException.class,
                    "não encontrado", () -> service.remover(Integer.MAX_VALUE));

            // ---------- produto já vendido ----------
            pedidoTesteId = inserirPedidoComItem(b.getId());
            esperaErro("excluir produto já vendido", ProdutoEmUsoException.class, "vendido",
                    () -> service.remover(b.getId()));
            verificar("o produto vendido continua no banco",
                    service.buscarPorId(b.getId()).getId().equals(b.getId()));

            // ---------- busca ----------
            verificar("buscarPorNome acha os 2 produtos pelo marcador",
                    service.buscarPorNome(M).size() == 2);
            esperaErro("buscar por nome em branco", DadosInvalidosException.class, "nome",
                    () -> service.buscarPorNome("   "));

            // ---------- mensagens e conexões ----------
            verificar("nenhuma mensagem expôs texto técnico do MySQL", !vazouTexto);

            int antes = conexoesAbertas();
            for (int i = 0; i < 5; i++) {
                service.listar();
                service.buscarPorId(a.getId());
                service.buscarPorNome(M);
                try {
                    service.cadastrar(M + " Teste B", "x", "1", 1);   // falha de propósito
                } catch (ProdutoDuplicadoException ignorada) {
                    // esperado
                }
                try {
                    service.remover(b.getId());                       // falha de propósito
                } catch (ProdutoEmUsoException ignorada) {
                    // esperado
                }
            }
            int depois = conexoesAbertas();
            verificar("conexões não vazam, nem nas operações que falham (antes=" + antes
                    + ", depois=" + depois + ")", depois <= antes);
        } finally {
            limpar();
        }
        System.out.println("\nAprovados: " + aprovados + " | Reprovados: " + reprovados);
    }

    // Conversão do preço digitado: lógica pura, sem banco
    private static void verificarConversaoDePreco() {
        String[][] aceitos = {
                {"19,90", "19.90"}, {"19.9", "19.90"}, {"19", "19.00"}, {"19,9", "19.90"},
                {"R$ 19,90", "19.90"}, {" 12,5 ", "12.50"}, {"0", "0.00"},
                {"99999999,99", "99999999.99"}
        };
        for (String[] caso : aceitos) {
            boolean ok;
            try {
                ok = ValidadorProduto.converterPreco(caso[0])
                        .compareTo(new BigDecimal(caso[1])) == 0;
            } catch (DadosInvalidosException e) {
                ok = false;
            }
            verificar("preço '" + caso[0] + "' vale " + caso[1], ok);
        }

        String[] recusados = {"", "   ", "abc", "1e3", "+5", "-5", "19,999", "1.234,56",
                "19,", ",5", "1,2,3", "R$", null};
        for (String texto : recusados) {
            boolean recusou;
            try {
                ValidadorProduto.converterPreco(texto);
                recusou = false;
            } catch (DadosInvalidosException e) {
                recusou = true;
            }
            verificar("preço " + (texto == null ? "nulo" : "'" + texto + "'") + " é recusado",
                    recusou);
        }
    }

    private static void esperaErro(String nome, Class<? extends NegocioException> tipo,
                                   String trecho, Acao acao) {
        try {
            acao.executar();
            verificar(nome + " (nenhuma exceção foi lançada)", false);
        } catch (NegocioException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("Duplicate") || msg.contains("SQL") || msg.contains("uk_")
                    || msg.contains("Exception") || msg.contains("java.")) {
                vazouTexto = true;
            }
            verificar(nome + " -> " + msg, tipo.isInstance(e) && msg.contains(trecho));
        } catch (Exception e) {
            verificar(nome + " (exceção inesperada: " + e.getClass().getSimpleName() + ")", false);
        }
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
        numero++;
        if (ok) aprovados++; else reprovados++;
        System.out.println((ok ? "[OK]    " : "[FALHA] ") + numero + ". " + nome);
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