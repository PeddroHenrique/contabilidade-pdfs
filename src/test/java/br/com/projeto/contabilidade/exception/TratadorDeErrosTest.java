package br.com.projeto.contabilidade.exception;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser
public class TratadorDeErrosTest {

    private final MockMvc mockMvc;

    @Autowired
    public TratadorDeErrosTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void clienteInexistente_deveMostrarPaginaNaoEncontrada() throws Exception {
        mockMvc.perform(get("/clientes/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erro/nao-encontrado"))
                .andExpect(content().string(containsString("Cliente não encontrado")));
    }

    @Test
    void arquivoInexistente_deveMostrarPaginaNaoEncontrada() throws Exception {
        mockMvc.perform(get("/arquivos/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erro/nao-encontrado"))
                .andExpect(content().string(containsString("Arquivo não encontrado")));
    }

    @Test
    void excluirArquivoInexistente_deveResponder404() throws Exception {
        mockMvc.perform(post("/arquivos/999/excluir").with(csrf()))
                .andExpect(status().isNotFound());
    }
}
