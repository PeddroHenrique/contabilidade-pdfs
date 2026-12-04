package br.com.projeto.contabilidade.service;

import br.com.projeto.contabilidade.dto.ClienteForm;
import br.com.projeto.contabilidade.exception.RecursoNaoEncontradoException;
import br.com.projeto.contabilidade.model.Arquivo;
import br.com.projeto.contabilidade.model.Cliente;
import br.com.projeto.contabilidade.repository.ArquivoRepository;
import br.com.projeto.contabilidade.repository.ClienteRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Transactional(readOnly = true)
@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    private final ArquivoRepository arquivoRepository;

    public ClienteService(ClienteRepository clienteRepository, ArquivoRepository arquivoRepository) {
        this.clienteRepository = clienteRepository;
        this.arquivoRepository = arquivoRepository;
    }

    public List<Cliente> listarClientes() {
        return clienteRepository.findAll(Sort.by("nome"));
    }

    public Page<Cliente> listarClientesPaginacao(Pageable pageable) {
        return clienteRepository.findAll(pageable);
    }

    public Cliente listarCliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado"));
    }

    @Transactional
    public Cliente criarCliente(ClienteForm clienteForm) {
        Cliente cliente = new Cliente();
        cliente.setNome(clienteForm.nome().trim());
        return clienteRepository.save(cliente);
    }
    @Transactional
    public Cliente atualizarCliente(Long id, ClienteForm clienteForm) {
        Cliente cliente = listarCliente(id);
        cliente.setNome(clienteForm.nome().trim());
        return clienteRepository.save(cliente);
    }

    @Transactional
    public void deletarCliente(Long id) throws IOException {
        List<Arquivo> arquivos = arquivoRepository.findAllByClienteId(id);

        for (Arquivo arquivo : arquivos) {
            Files.deleteIfExists(Paths.get(arquivo.getCaminhoArquivo()));
        }
        clienteRepository.deleteById(id);
    }
}
