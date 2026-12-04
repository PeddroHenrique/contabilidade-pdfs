package br.com.projeto.contabilidade.service;

import br.com.projeto.contabilidade.dto.ArquivoForm;
import br.com.projeto.contabilidade.exception.RecursoNaoEncontradoException;
import br.com.projeto.contabilidade.model.Arquivo;
import br.com.projeto.contabilidade.repository.ArquivoRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Transactional(readOnly = true)
@Service
public class ArquivoService {

    private final String uploadDir;
    private final ArquivoRepository arquivoRepository;
    private final ClienteService clienteService;

    public ArquivoService(ArquivoRepository arquivoRepository,
                          ClienteService clienteService,
                          @Value("${app.upload-dir}") String uploadDir) {
        this.arquivoRepository = arquivoRepository;
        this.clienteService = clienteService;
        this.uploadDir = uploadDir;
    }

    public List<Arquivo> listarArquivos() {
        return arquivoRepository.findAll();
    }

    public Arquivo listarArquivoPorId(Long id) {
        return arquivoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Arquivo não encontrado"));
    }
    
    public Page<Arquivo> listarArquivosPaginacao(Pageable pageable) {
        return arquivoRepository.findAllByOrderByIdDesc(pageable);
    }

    public Page<Arquivo> listarArquivosPorNomeCliente(String nome, Pageable pageable) {
        return arquivoRepository.findByClienteNomeOrderByIdDesc(nome, pageable);
    }

    @Transactional
    public Arquivo criarArquivo(ArquivoForm form, MultipartFile pdf) throws IOException {
        Arquivo arquivo = new Arquivo();
        preencher(arquivo, form);
        gravarPdf(arquivo, pdf);
        return arquivoRepository.save(arquivo);
    }

    @Transactional
    public Arquivo atualizarArquivo(Long id, ArquivoForm form,MultipartFile pdf) throws IOException {
        Arquivo arquivo = listarArquivoPorId(id);
        preencher(arquivo, form);

        if (pdf != null && !pdf.isEmpty()) {
            String caminhoAntigo = arquivo.getCaminhoArquivo();
            gravarPdf(arquivo, pdf);
            Files.deleteIfExists(Paths.get(caminhoAntigo));
        }
        return arquivoRepository.save(arquivo);
    }

    private void preencher(Arquivo arquivo, ArquivoForm form) {
        arquivo.setApelidoArquivo(form.apelidoArquivo().trim());
        arquivo.setCliente(clienteService.listarCliente(form.clienteId()));
    }

    private void gravarPdf(Arquivo arquivo, MultipartFile pdf) throws IOException {
        if (pdf == null || pdf.isEmpty()) {
            throw new IllegalArgumentException("Arquivo não pode ser nulo ou vazio");
        }

        Path uploadPath = Paths.get(uploadDir);
        Files.createDirectories(uploadPath);

        String nomeArquivo = System.currentTimeMillis() + "_" + pdf.getOriginalFilename();
        Path filePath = uploadPath.resolve(nomeArquivo);

        Files.copy(pdf.getInputStream(), filePath);
        arquivo.setCaminhoArquivo(filePath.toString());
        arquivo.setNomeArquivo(pdf.getOriginalFilename());
    }

    @Transactional
    public void deletarArquivo(Long id) throws IOException {
        Arquivo arquivoExistente = listarArquivoPorId(id);

        Files.deleteIfExists(Paths.get(arquivoExistente.getCaminhoArquivo()));

        arquivoRepository.delete(arquivoExistente);
    }
}
