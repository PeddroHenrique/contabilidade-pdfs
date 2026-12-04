package br.com.projeto.contabilidade.service;

import br.com.projeto.contabilidade.dto.ArquivoForm;
import br.com.projeto.contabilidade.exception.RecursoNaoEncontradoException;
import br.com.projeto.contabilidade.model.Arquivo;
import br.com.projeto.contabilidade.model.Cliente;
import br.com.projeto.contabilidade.repository.ArquivoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArquivoServiceTest {

    @Mock
    private ArquivoRepository arquivoRepository;

    @Mock
    private ClienteService clienteService;

    private ArquivoService arquivoService;
    private Cliente cliente;
    private Arquivo arquivo;
    private MultipartFile mockMultipartFile;
    private Path tempUploadDir;

    @BeforeEach
    void setUp() throws IOException {

        cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Cliente Test");

        // Cria um diretório temporário exclusivo para cada teste
        tempUploadDir = Files.createTempDirectory("test-uploads-");

        // cria o service com o mock e a pasta temporária
        arquivoService = new ArquivoService(arquivoRepository, clienteService, tempUploadDir.toString());

        // É necessário o caminho do arquivo para que os testes de salvamento funcionem
        arquivo = new Arquivo();
        arquivo.setId(1L);
        arquivo.setNomeArquivo("documento.pdf");
        arquivo.setCaminhoArquivo(tempUploadDir.resolve("documento.pdf").toString());
        arquivo.setCliente(cliente);

        // Cria o mock de um MultipartFile
        mockMultipartFile = new MockMultipartFile(
                "file", "documento.pdf", "application/pdf", "conteudo do arquivo".getBytes()
        );
    }

    @AfterEach
    void tearDown() throws IOException {
        try {
            Files.walk(tempUploadDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            System.err.println("Falha ao deletar arquivo temporario" + path);
                        }
                    });
        } catch (IOException e) {
            System.err.println("Warning: Falha durante limpeza do diretório temporário");
        }
    }

    @Test
    @DisplayName("Should return all documents")
    void listarArquivos() {
        // Arrange
        List<Arquivo> arquivos = Arrays.asList(arquivo);
        when(arquivoRepository.findAll()).thenReturn(arquivos);

        // Act
        List<Arquivo> resultado = arquivoService.listarArquivos();

        // Assert
        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getNomeArquivo()).isEqualTo("documento.pdf");
        verify(arquivoRepository).findAll();
    }

    @Test
    @DisplayName("Should return a document when id exists")
    void listarArquivoPorId_seExistir() {
        when(arquivoRepository.findById(1L)).thenReturn(Optional.of(arquivo));

        Arquivo resultado = arquivoService.listarArquivoPorId(1L);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getNomeArquivo()).isEqualTo("documento.pdf");
        verify(arquivoRepository).findById(1L);
    }

    @Test
    @DisplayName("Should return a document when id exists")
    void listarArquivoPorId_seNaoExistir() {
        when(arquivoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> arquivoService.listarArquivoPorId(1L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Arquivo não encontrado");
    }

    @Test
    void listarArquivosPaginacao() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Arquivo> paginaArquivo = new PageImpl<>(Arrays.asList(arquivo));
        when(arquivoRepository.findAllByOrderByIdDesc(pageable))
                .thenReturn(paginaArquivo);

        Page<Arquivo> resultado = arquivoService.listarArquivosPaginacao(pageable);

        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().get(0).getNomeArquivo()).isEqualTo("documento.pdf");
        verify(arquivoRepository).findAllByOrderByIdDesc(pageable);
    }

    @Test
    void listarArquivosPorNomeCliente() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Arquivo> paginaArquivo = new PageImpl<>(Arrays.asList(arquivo));
        when(arquivoRepository.findByClienteNomeOrderByIdDesc("Cliente Test", pageable))
                .thenReturn(paginaArquivo);

        Page<Arquivo> resultado = arquivoService.listarArquivosPorNomeCliente("Cliente Test", pageable);

        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().get(0).getNomeArquivo()).isEqualTo("documento.pdf");
        verify(arquivoRepository).findByClienteNomeOrderByIdDesc("Cliente Test", pageable);
    }

    @Test
    void criarArquivo_deveGravarOPdfESalvar() throws IOException {
        when(clienteService.listarCliente(1L)).thenReturn(cliente);
        when(arquivoRepository.save(any(Arquivo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Arquivo resultado = arquivoService.criarArquivo(new ArquivoForm(1L, " Balanço"), mockMultipartFile);

        verify(arquivoRepository).save(resultado);
        assertThat(resultado.getApelidoArquivo()).isEqualTo("Balanço");
        assertThat(resultado.getCliente()).isEqualTo(cliente);
        assertThat(resultado.getNomeArquivo()).isEqualTo("documento.pdf");
        assertThat(Paths.get(resultado.getCaminhoArquivo())).exists();
    }

    @Test
    void criarArquivo_semPdf_deveLancarExcecao() {
        when(clienteService.listarCliente(1L)).thenReturn(cliente);

        assertThatThrownBy(() -> arquivoService.criarArquivo(new ArquivoForm(1L, "Balanço"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Arquivo não pode ser nulo ou vazio");
        verify(arquivoRepository, never()).save(any());
    }

    @Test
    void atualizarArquivo_comPdfNovo_deveTrocarOPdfEApagarOAntigo() throws IOException {
        Path pdfAntigo = tempUploadDir.resolve("antigo.pdf");
        Files.write(pdfAntigo, "conteudo antigo".getBytes());
        arquivo.setCaminhoArquivo(pdfAntigo.toString());
        when(arquivoRepository.findById(1L)).thenReturn(Optional.of(arquivo));
        when(clienteService.listarCliente(1L)).thenReturn(cliente);
        when(arquivoRepository.save(arquivo)).thenReturn(arquivo);

        arquivoService.atualizarArquivo(1L, new ArquivoForm(1L, "Apelido novo"), mockMultipartFile);

        assertThat(pdfAntigo).doesNotExist();
        assertThat(Paths.get(arquivo.getCaminhoArquivo())).exists();
        assertThat(arquivo.getNomeArquivo()).isEqualTo("documento.pdf");
        assertThat(arquivo.getApelidoArquivo()).isEqualTo("Apelido novo");
    }

    @Test
    void atualizarArquivo_semPdfNovo_deveManterOPdfAtual() throws IOException {
        Path pdfAtual = tempUploadDir.resolve("atual.pdf");
        Files.write(pdfAtual, "conteudo atual".getBytes());
        arquivo.setNomeArquivo("atual.pdf");
        arquivo.setCaminhoArquivo(pdfAtual.toString());

        Cliente outroCliente = new Cliente();
        outroCliente.setId(2L);

        when(arquivoRepository.findById(1L)).thenReturn(Optional.of(arquivo));
        when(clienteService.listarCliente(2L)).thenReturn(outroCliente);
        when(arquivoRepository.save(arquivo)).thenReturn(arquivo);
        // o navegador manda um arquivo vazio quando nenhum PDF é escolhido
        MultipartFile semPdf = new MockMultipartFile("file", "", "application/octet-stream", new byte[0]);

        arquivoService.atualizarArquivo(1L, new ArquivoForm(2L, "Apelido novo"), semPdf);

        assertThat(arquivo.getApelidoArquivo()).isEqualTo("Apelido novo");
        assertThat(arquivo.getCliente()).isEqualTo(outroCliente);
        assertThat(arquivo.getNomeArquivo()).isEqualTo("atual.pdf");
        assertThat(arquivo.getCaminhoArquivo()).isEqualTo(pdfAtual.toString());
        assertThat(pdfAtual).exists();
    }

    @Test
    void atualizarArquivo_inexistente_deveLancarExcecao() {
        when(arquivoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> arquivoService.atualizarArquivo(999L, new ArquivoForm(1L, "Apelido"), mockMultipartFile))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Arquivo não encontrado");
    }

    @Test
    @DisplayName("Should delete the file successfully")
    void deletarArquivo_comSucesso() throws IOException {
        // arrange
        when(arquivoRepository.findById(arquivo.getId())).thenReturn(Optional.of(arquivo));
        doNothing().when(arquivoRepository).delete(arquivo);
        try(MockedStatic<Files> mockedFiles = mockStatic(Files.class)) {
            mockedFiles.when(() -> Files.deleteIfExists(Paths.get(arquivo.getCaminhoArquivo())))
                    .thenReturn(true);

            // act
            arquivoService.deletarArquivo(arquivo.getId());

            // assert
            verify(arquivoRepository).findById(arquivo.getId());
            verify(arquivoRepository).delete(arquivo);
            mockedFiles.verify(() -> Files.deleteIfExists(Paths.get(arquivo.getCaminhoArquivo())));
        }
    }

    @Test
    @DisplayName("Should delete the file successfully")
    void deletarArquivo_arquivoNaoEncontrado() {

        when(arquivoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> arquivoService.deletarArquivo(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Arquivo não encontrado");

        verify(arquivoRepository).findById(999L);
        verify(arquivoRepository, never()).delete(any());
    }
}