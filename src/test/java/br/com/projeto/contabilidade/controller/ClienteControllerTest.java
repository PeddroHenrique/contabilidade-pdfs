package br.com.projeto.contabilidade.controller;

import br.com.projeto.contabilidade.dto.ClienteForm;
import br.com.projeto.contabilidade.model.Cliente;
import br.com.projeto.contabilidade.service.ClienteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteControllerTest {

    @Mock
    private ClienteService clienteService;

    @Mock
    private Model model;

    @InjectMocks
    private ClienteController clienteController;

    private RedirectAttributesModelMap redirectAttributes;
    private Cliente cliente;
    private List<Cliente> clientes;
    private Page<Cliente> clientesPage;

    @BeforeEach
    void setUp(){

        cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Cliente");

        clientes = Arrays.asList(cliente);
        clientesPage = new PageImpl<>(clientes);

        redirectAttributes = new RedirectAttributesModelMap();
    }

    @Test
    @DisplayName("Should return the correct view for listarClientes")
    void listarClientes() {
        Pageable pageable = PageRequest.of(0, 10);
        when(clienteService.listarClientesPaginacao(any(Pageable.class))).thenReturn(clientesPage);

        String viewName = clienteController.listarClientes(0, 10, model);

        assertThat(viewName).isEqualTo("cliente/listar-cliente");
        verify(clienteService).listarClientesPaginacao(pageable);
        verify(model).addAttribute("clientes", clientes);
        verify(model).addAttribute("totalPages", clientesPage.getTotalPages());
        verify(model).addAttribute("totalItems", clientesPage.getTotalElements());
        verify(model).addAttribute("currentPage", 0);
        verify(model).addAttribute("size", 10);
    }

    @Test
    @DisplayName("Should return the correct view for formularioClientes")
    void formularioClientes_deveMostrarFormularioVazio() {
        String viewName = clienteController.formularioClientes(model);

        assertThat(viewName).isEqualTo("cliente/formulario-cliente");
        verify(model).addAttribute("cliente", ClienteForm.vazio());
    }

    @Test
    void criarClientes_comDadosValidos_deveSalvarERedirecionar() {
        ClienteForm form = new ClienteForm("Novo cliente");
        BindingResult result = new BeanPropertyBindingResult(form, "cliente");

        String viewName = clienteController.criarCliente(form, result, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/clientes");
        verify(clienteService).criarCliente(form);
        assertThat(redirectAttributes.getFlashAttributes().get("sucesso"))
                .isEqualTo("Cliente salvo com sucesso.");
    }

    @Test
    void criarCliente_comErroDeValidacao_deveVoltarParaOFormulario() {
        ClienteForm form = new ClienteForm("");
        BindingResult result = new BeanPropertyBindingResult(form, "cliente");
        result.reject("nome.obrigatorio");

        String viewName = clienteController.criarCliente(form, result, redirectAttributes);
        assertThat(viewName).isEqualTo("cliente/formulario-cliente");
        verifyNoInteractions(clienteService);
    }

    @Test
    void atualizarCliente_comDadosValidos_deveSalvarERedirecionar() {
        ClienteForm form = new ClienteForm("Nome novo");
        BindingResult result = new BeanPropertyBindingResult(form, "cliente");

        String viewName = clienteController.atualizarCliente(1L, form, result, model);

        assertThat(viewName).isEqualTo("redirect:/clientes");
        verify(clienteService).atualizarCliente(1L, form);
    }

    @Test
    void atualizarCliente_ComErroDeValidacao_deveVoltarParaAEdicao() {
        ClienteForm form = new ClienteForm("");
        BindingResult result = new BeanPropertyBindingResult(form, "cliente");
        result.reject("nome.obrigatorio");

        String viewName = clienteController.atualizarCliente(1L, form, result, model);

        assertThat(viewName).isEqualTo("cliente/editar-cliente");
        verify(model).addAttribute("clienteId", 1L);
        verifyNoInteractions(clienteService);
    }

    @Test
    void editarCliente_deveMostrarFormularioPreenchido() {
        when(clienteService.listarCliente(anyLong())).thenReturn(cliente);

        String viewName = clienteController.editarCliente(1L, model);

        assertThat(viewName).isEqualTo("cliente/editar-cliente");
        verify(clienteService).listarCliente(1l);
        verify(model).addAttribute("cliente", new ClienteForm("Cliente"));
        verify(model).addAttribute("clienteId", 1L);
    }

    @Test
    @DisplayName("Should return the correct view for visualizarCliente")
    void visualizarCliente() {
        when(clienteService.listarCliente(anyLong())).thenReturn(cliente);

        String viewName = clienteController.visualizarCliente(1L, model);

        assertThat(viewName).isEqualTo("cliente/visualizar-cliente");
        verify(model).addAttribute("cliente", cliente);
    }

    @Test
    void deletarCliente() throws IOException {
        doNothing().when(clienteService).deletarCliente(anyLong());

        String viewName = clienteController.deletarCliente(1L, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/clientes");
        assertThat(redirectAttributes.getFlashAttributes().get("sucesso"))
                .isEqualTo("Cliente excluído com sucesso.");
        verify(clienteService).deletarCliente(1L);
    }

    @Test
    void deletarCliente_comErroAoApagarOsPdfs_deveMostrarMensagemDeErro() throws IOException {
        doThrow(IOException.class).when(clienteService).deletarCliente(anyLong());

        String viewName = clienteController.deletarCliente(1L, redirectAttributes);

        assertThat(viewName).isEqualTo("redirect:/clientes");
        assertThat(redirectAttributes.getFlashAttributes().get("erro"))
                .isEqualTo("Não foi possível excluir o cliente. Tente novamente.");
    }
}