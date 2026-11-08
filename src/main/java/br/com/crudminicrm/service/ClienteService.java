package br.com.crudminicrm.service;

import br.com.crudminicrm.dao.ClienteDao;
import br.com.crudminicrm.entities.Cliente;
import br.com.crudminicrm.exception.ClienteDuplicadoException;
import br.com.crudminicrm.exception.ClienteNaoEncontradoException;
import br.com.crudminicrm.exception.DadosInvalidosException;
import br.com.crudminicrm.exception.ErroDeBancoException;
import br.com.crudminicrm.exception.NegocioException;

import java.sql.SQLException;
import java.util.List;

public class ClienteService {

    private static final int MAX_NOME = 100;
    private static final int MAX_EMAIL = 100;
    private static final int ERRO_DUPLICIDADE = 1062;

    private final ClienteDao dao;

    public ClienteService() {
        this(new ClienteDao());
    }

    public ClienteService(ClienteDao dao) {
        this.dao = dao;
    }

    public Cliente cadastrar(String nome, String cpf, String email, String telefone)
            throws NegocioException {
        Cliente cliente = montar(null, nome, cpf, email, telefone);
        try {
            dao.cadastrar(cliente);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        return buscarPorId(cliente.getId());
    }

    public Cliente atualizar(int id, String nome, String cpf, String email, String telefone)
            throws NegocioException {
        Cliente cliente = montar(id, nome, cpf, email, telefone);
        boolean atualizou;
        try {
            atualizou = dao.atualizar(cliente);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        if (!atualizou) {
            throw new ClienteNaoEncontradoException(id);
        }
        return buscarPorId(id);
    }

    public void excluir(int id) throws NegocioException {
        boolean excluiu;
        try {
            excluiu = dao.excluir(id);
        } catch (SQLException e) {
            throw traduzir(e);
        }
        if (!excluiu) {
            throw new ClienteNaoEncontradoException(id);
        }
    }

    public Cliente buscarPorId(int id) throws NegocioException {
        try {
            return dao.buscarPorId(id)
                    .orElseThrow(() -> new ClienteNaoEncontradoException(id));
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    public List<Cliente> listar() throws NegocioException {
        try {
            return dao.listarTodos();
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    public List<Cliente> buscarPorNome(String nome) throws NegocioException {
        String termo = ValidadorCliente.limpar(nome);
        if (termo.isEmpty()) {
            throw new DadosInvalidosException("Informe o nome (ou parte dele) para buscar.");
        }
        try {
            return dao.buscarNome(termo);
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    // Valida, normaliza e monta o Cliente. Nada disso depende do banco.
    private Cliente montar(Integer id, String nome, String cpf, String email, String telefone)
            throws DadosInvalidosException {

        String nomeLimpo = ValidadorCliente.limpar(nome);
        if (nomeLimpo.isEmpty()) {
            throw new DadosInvalidosException("Informe o nome do cliente.");
        }
        if (nomeLimpo.length() > MAX_NOME) {
            throw new DadosInvalidosException(
                    "O nome pode ter no máximo " + MAX_NOME + " caracteres.");
        }

        if (!ValidadorCliente.cpfValido(cpf)) {
            throw new DadosInvalidosException("CPF inválido.");
        }

        String emailLimpo = ValidadorCliente.limpar(email).toLowerCase();
        if (emailLimpo.length() > MAX_EMAIL) {
            throw new DadosInvalidosException(
                    "O e-mail pode ter no máximo " + MAX_EMAIL + " caracteres.");
        }
        if (!ValidadorCliente.emailValido(emailLimpo)) {
            throw new DadosInvalidosException("E-mail inválido.");
        }

        if (!ValidadorCliente.telefoneValido(telefone)) {
            throw new DadosInvalidosException("Telefone inválido. Informe o DDD e o número.");
        }

        return new Cliente(id, nomeLimpo,
                ValidadorCliente.somenteDigitos(cpf),
                emailLimpo,
                ValidadorCliente.somenteDigitos(telefone),
                null);
    }

    // Transforma a SQLException técnica em uma exceção com mensagem para o usuário
    private NegocioException traduzir(SQLException e) {
        if (e.getErrorCode() == ERRO_DUPLICIDADE) {
            String detalhe = e.getMessage() == null ? "" : e.getMessage();
            if (detalhe.contains("uk_cliente_cpf")) {
                return new ClienteDuplicadoException("Já existe um cliente cadastrado com este CPF.");
            }
            if (detalhe.contains("uk_cliente_email")) {
                return new ClienteDuplicadoException("Já existe um cliente cadastrado com este e-mail.");
            }
            return new ClienteDuplicadoException("Já existe um cliente cadastrado com estes dados.");
        }
        return new ErroDeBancoException(
                "Não foi possível concluir a operação no banco de dados. Tente novamente.", e);
    }
}