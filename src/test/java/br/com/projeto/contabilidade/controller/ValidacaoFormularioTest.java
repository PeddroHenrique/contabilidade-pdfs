package br.com.projeto.contabilidade.controller;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser
public class ValidacaoFormularioTest {

    private final MockMvc mockMvc;

    @Autowired
    public ValidacaoFormularioTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void criarCliente_comNomeEmBranco_deveVoltarComErroNoCampo() throws Exception {
        mockMvc.perform(post("/clientes").param("nome", "   ").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("cliente/formulario-cliente"))
                .andExpect(model().attributeHasFieldErrors("cliente", "nome"))
                .andExpect(content().string(containsString("Informe o nome do cliente.")));
    }

    @Test
    void criarCliente_comNomeMuitoLongo_deveVoltarComErroNoCampo() throws Exception {
        mockMvc.perform(post("/clientes").param("nome", "a".repeat(256)).with(csrf()))
                .andExpect(view().name("/cliente/formulario-cliente"))
                .andExpect(content().string(containsString("O nome pode ter no máximo 255 caracteres.")));
    }

    @Test
    void atualizarClienteInexistente_deveResponder404() throws Exception {
        mockMvc.perform(post("/clientes/999").param("nome", "Nome").with(csrf()))
                .andExpect(status().isNotFound());
    }
}
