package br.com.projeto.contabilidade.service;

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

    public ArquivoService(ArquivoRepository arquivoRepository,
                          @Value("${app.upload-dir}") String uploadDir) {
        this.arquivoRepository = arquivoRepository;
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
    public void salvarArquivo(MultipartFile file, Arquivo dados) throws IOException {
        boolean temPdfNovo = file != null && !file.isEmpty();

        Arquivo arquivo;
        if (dados.getId() == null) {
            if (!temPdfNovo) {
                throw new IllegalArgumentException("Arquivo não pode ser nulo ou vazio");
            }
            arquivo = dados;
        } else {
            // edição: parte do registro salvo no banco, e não de campos escondidos do formulário
            arquivo = listarArquivoPorId(dados.getId());
            arquivo.setApelidoArquivo(dados.getApelidoArquivo());
            arquivo.setCliente(dados.getCliente());
        }

        if (!temPdfNovo) {
            // só os dados mudaram: o PDF que já estava salvo continua o mesmo
            arquivoRepository.save(arquivo);
            return;
        }

        // um PDF novo substitui o antigo
        if (arquivo.getCaminhoArquivo() != null) {
            Files.deleteIfExists(Paths.get(arquivo.getCaminhoArquivo()));
        }
        // verifica se o diretório existe, se não, cria
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // gera um nome único
        String nomeArquivo = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path filePath = uploadPath.resolve(nomeArquivo);

        // salva o arquivo no diretório
        Files.copy(file.getInputStream(), filePath);
        arquivo.setCaminhoArquivo(filePath.toString());
        arquivo.setNomeArquivo(file.getOriginalFilename());

        arquivoRepository.save(arquivo);
    }

    @Transactional
    public void deletarArquivo(Long id) throws IOException {
        Arquivo arquivoExistente = listarArquivoPorId(id);

        Files.deleteIfExists(Paths.get(arquivoExistente.getCaminhoArquivo()));

        arquivoRepository.delete(arquivoExistente);
    }
}
