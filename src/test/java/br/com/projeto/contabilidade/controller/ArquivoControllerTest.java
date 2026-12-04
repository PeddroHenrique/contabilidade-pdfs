package br.com.projeto.contabilidade.controller;

import br.com.projeto.contabilidade.dto.ArquivoForm;
import br.com.projeto.contabilidade.model.Arquivo;
import br.com.projeto.contabilidade.model.Cliente;
import br.com.projeto.contabilidade.service.ArquivoService;
import br.com.projeto.contabilidade.service.ClienteService;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArquivoControllerTest {

    @Mock
    private ArquivoService arquivoService;

    @Mock
    private ClienteService clienteService;

    @Mock
    private Model model;

    @Mock
    private MultipartFile file;

    @Mock
    private HttpServletResponse response;

    @Mock
    private ServletOutputStream servletOutputStream;

    @InjectMocks
    private ArquivoController arquivoController;

    private RedirectAttributesModelMap redirectAttributes;
    private Cliente cliente;
    private List<Cliente> clientes;
    private Arquivo arquivo;
    private List<Arquivo> arquivos;
    private Page<Arquivo> arquivosPage;

    @BeforeEach
    void setUp() {

        cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Cliente");
        clientes = Arrays.asList(cliente);

        arquivo = new Arquivo();
        arquivo.setId(1L);
        arquivo.setNomeArquivo("Arquivo.pdf");
        arquivo.setCaminhoArquivo("/caminho/para/Arquivo.pdf");
        arquivo.setCliente(cliente);

        arquivos = Arrays.asList(arquivo);
        arquivosPage = new PageImpl<>(arquivos);

        redirectAttributes = new RedirectAttributesModelMap();
    }

    @Test
    @DisplayName("Should return the correct view for listarArquivos with all arquivos")
    void listarArquivos_semSearch() {
        Pageable pageable = PageRequest.of(0, 10);
        when(arquivoService.listarArquivosPaginacao(any(Pageable.class))).thenReturn(arquivosPage);

        String viewName = arquivoController.listarArquivos(0, 10, null, model);

        assertThat(viewName).isEqualTo("arquivo/listar-arquivo");
        verify(arquivoService).listarArquivosPaginacao(pageable);
        verify(model).addAttribute("arquivos", arquivos);
        verify(model).addAttribute("totalPages", arquivosPage.getTotalPages());
        verify(model).addAttribute("totalItems", arquivosPage.getTotalElements());
        verify(model).addAttribute("currentPage", 0);
        verify(model).addAttribute("size", 10);
        verify(model).addAttribute("search", null);
    }

    @Test
    @DisplayName("Should return the correct view for listarArquivos with search")
    void listarArquivos_comSearch() {
        String search = "teste";
        Pageable pageable = PageRequest.of(0, 10);
        when(arquivoService.listarArquivosPorNomeCliente(anyString(), any(Pageable.class)))
                .thenReturn(arquivosPage);

        String viewName = arquivoController.listarArquivos(0, 10, search, model);

        assertThat(viewName).isEqualTo("arquivo/listar-arquivo");
        verify(arquivoService).listarArquivosPorNomeCliente(search, pageable);
        verify(model).addAttribute("arquivos", arquivos);
        verify(model).addAttribute("totalPages", arquivosPage.getTotalPages());
        verify(model).addAttribute("totalItems", arquivosPage.getTotalElements());
        verify(model).addAttribute("currentPage", 0);
        verify(model).addAttribute("size", 10);
        verify(model).addAttribute("search", search);
    }

    @Test
    void formularioArquivos_deveMostrarFormularioVazio() {
        when(clienteService.listarClientes()).thenReturn(clientes);

        String viewName = arquivoController.formularioArquivos(model);

        assertThat(viewName).isEqualTo("arquivo/formulario-arquivo");
        verify(model).addAttribute("arquivo", ArquivoForm.vazio());
        verify(model).addAttribute("clientes", clientes);
    }

    @Test
    void criarArquivo_comDadosValidos_deveSalvarERedirecionar() throws IOException {
        ArquivoForm form = new ArquivoForm(1L, "Balanço");
        BindingResult result = new BeanPropertyBindingResult(form, "arquivo");
        when(file.isEmpty()).thenReturn(false);

        String viewName = arquivoController.criarArquivo(form, result, file, model, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/arquivos");
        verify(arquivoService).criarArquivo(form, file);
        assertThat(redirectAttributes.getFlashAttributes().get("sucesso"))
                .isEqualTo("Arquivo salvo com sucesso.");
    }

    @Test
    void criarArquivo_comErroAoGravar_deveMostrarMensagemDeErro() throws IOException {
        ArquivoForm form = new ArquivoForm(1L, "Balanço");
        BindingResult result = new BeanPropertyBindingResult(form, "arquivo");
        when(file.isEmpty()).thenReturn(false);
        doThrow(new IOException()).when(arquivoService).criarArquivo(form, file);

        String viewName = arquivoController.criarArquivo(form, result, file, model, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/arquivos");
        assertThat(redirectAttributes.getFlashAttributes()).containsOnlyKeys("erro");
        assertThat(redirectAttributes.getFlashAttributes().get("erro"))
                .isEqualTo("Não foi possível salvar o arquivo. Tente novamente.");
    }

    @Test
    void criarArquivo_semPdf_deveVoltarParaOFormularioComErro() {
        ArquivoForm form = new ArquivoForm(1L, "Balanço");
        BindingResult result = new BeanPropertyBindingResult(form, "arquivo");
        when(file.isEmpty()).thenReturn(true);
        when(clienteService.listarClientes()).thenReturn(clientes);

        String viewName = arquivoController.criarArquivo(form, result, file, model, redirectAttributes);

        assertThat(viewName).isEqualTo("arquivo/formulario-arquivo");
        assertThat(result.getGlobalError().getDefaultMessage()).isEqualTo("Escolha um arquivo PDF.");
        verify(model).addAttribute("clientes", clientes);
        verifyNoInteractions(arquivoService);
    }

    @Test
    void editarArquivos_deveMostrarFormularioPreenchido() {
        arquivo.setApelidoArquivo("Balanço");
        when(arquivoService.listarArquivoPorId(anyLong())).thenReturn(arquivo);
        when(clienteService.listarClientes()).thenReturn(clientes);

        String viewName = arquivoController.editarArquivos(1L, model);

        assertThat(viewName).isEqualTo("arquivo/editar-arquivo");
        verify(model).addAttribute("arquivo", new ArquivoForm(1L, "Balanço"));
        verify(model).addAttribute("arquivoAtual", arquivo);
        verify(model).addAttribute("clientes", clientes);
    }

    @Test
    void atualizarArquivo_comDadosValidos_deveSalvarERedirecionar() throws IOException {
        ArquivoForm form = new ArquivoForm(1L, "Apelido novo");
        BindingResult result = new BeanPropertyBindingResult(form, "arquivo");

        String viewName = arquivoController.atualizarArquivo(1L, form, result, file, model, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/arquivos");
        verify(arquivoService).atualizarArquivo(1L, form, file);
    }

    @Test
    @DisplayName("Should return the correct page for visualizarArquivos")
    void visualizarArquivos() {
        when(arquivoService.listarArquivoPorId(anyLong())).thenReturn(arquivo);

        String viewName = arquivoController.visualizarArquivos(1L, model);

        assertThat(viewName).isEqualTo("arquivo/visualizar-arquivo");
        verify(arquivoService).listarArquivoPorId(1L);
        verify(model).addAttribute("arquivo", arquivo);
    }

    @Test
    @DisplayName("Should delete without any exception")
    void deletarArquivos_semExcecao() throws IOException {
        doNothing().when(arquivoService).deletarArquivo(anyLong());

        String viewName = arquivoController.deletarArquivos(1L, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/arquivos");
        assertThat(redirectAttributes.getFlashAttributes().get("sucesso"))
                .isEqualTo("Arquivo excluído com sucesso.");
        verify(arquivoService).deletarArquivo(1L);
    }

    @Test
    @DisplayName("Should return an exception")
    void deletarArquivos_comExcecao() throws IOException {
        doThrow(IOException.class).when(arquivoService)
                .deletarArquivo(anyLong());

        String viewName = arquivoController.deletarArquivos(1L, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/arquivos");
        assertThat(redirectAttributes.getFlashAttributes().get("erro"))
                .isEqualTo("Não foi possível excluir o arquivo. Tente novamente.");
    }

    @Test
    @DisplayName("Should return a new page with an existing file")
    void visualizarPdf_arquivoExiste() throws IOException {
        when(arquivoService.listarArquivoPorId(anyLong())).thenReturn(arquivo);

        try (MockedStatic<Paths> pathMockedStatic = mockStatic(Paths.class);
             MockedStatic<Files> filesMockedStatic = mockStatic(Files.class)) {

            Path mockPath = mock(Path.class);
            when(response.getOutputStream()).thenReturn(servletOutputStream);
            pathMockedStatic.when(() -> Paths.get(anyString())).thenReturn(mockPath);
            filesMockedStatic.when(() -> Files.exists(any(Path.class))).thenReturn(true);
            doNothing().when(response).setContentType(anyString());
            doNothing().when(response).setHeader(anyString(), anyString());

            arquivoController.visualizarPdf(1L, response);

            verify(arquivoService).listarArquivoPorId(1L);
            verify(response).setContentType("application/pdf");
            verify(response).setHeader(eq("Content-Disposition"), anyString());
            filesMockedStatic.verify(() -> Files.exists(mockPath));
            filesMockedStatic.verify(() -> Files.copy(eq(mockPath), any()));
            verify(servletOutputStream).flush();
        }
    }

    @Test
    void visualizarPdf_nomeComAcentoEAspas_deveGerarCabecalhoValido() throws IOException {
        arquivo.setNomeArquivo("Relatório \"final\".pdf");
        when(arquivoService.listarArquivoPorId(anyLong())).thenReturn(arquivo);

        try (MockedStatic<Paths> pathsMockedStatic = mockStatic(Paths.class);
             MockedStatic<Files> filesMockedStatic = mockStatic(Files.class)) {

            Path mockPath = mock(Path.class);
            when(response.getOutputStream()).thenReturn(servletOutputStream);
            pathsMockedStatic.when(() -> Paths.get(anyString())).thenReturn(mockPath);
            filesMockedStatic.when(() -> Files.exists(any(Path.class))).thenReturn(true);

            arquivoController.visualizarPdf(1L, response);

            ArgumentCaptor<String> cabecalho = ArgumentCaptor.forClass(String.class);
            verify(response).setHeader(eq("Content-Disposition"), cabecalho.capture());
            assertThat(cabecalho.getValue())
                    .startsWith("inline")
                    .contains("filename*=UTF-8''Relat%C3%B3rio%20%22final%22.pdf");
        }
    }

    @Test
    @DisplayName("Should return a new page with an existing file")
    void visualizarPdf_arquivoNaoExiste() throws IOException {
        when(arquivoService.listarArquivoPorId(anyLong())).thenReturn(arquivo);

        try (MockedStatic<Paths> pathMockedStatic = mockStatic(Paths.class);
             MockedStatic<Files> filesMockedStatic = mockStatic(Files.class)) {

            Path mockPath = mock(Path.class);
            pathMockedStatic.when(() -> Paths.get(anyString())).thenReturn(mockPath);
            filesMockedStatic.when(() -> Files.exists(any(Path.class))).thenReturn(false);

            arquivoController.visualizarPdf(1L, response);

            verify(arquivoService).listarArquivoPorId(1L);
            filesMockedStatic.verify(() -> Files.exists(mockPath));
            verify(response).sendError(HttpServletResponse.SC_NOT_FOUND, "Arquivo não encontrado");
        }
    }
}