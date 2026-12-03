package br.com.projeto.contabilidade.controller;

import br.com.projeto.contabilidade.dto.ClienteForm;
import br.com.projeto.contabilidade.model.Cliente;
import br.com.projeto.contabilidade.service.ClienteService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private static final Logger log = LoggerFactory.getLogger(ClienteController.class);

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public String listarClientes(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Cliente> clientesPage = clienteService.listarClientesPaginacao(pageable);

        model.addAttribute("clientes", clientesPage.getContent());
        model.addAttribute("totalPages", clientesPage.getTotalPages());
        model.addAttribute("totalItems", clientesPage.getTotalElements());
        model.addAttribute("currentPage", page);
        model.addAttribute("size", size);
        return "cliente/listar-cliente";
    }

    @GetMapping("/novo")
    public String formularioClientes(Model model) {
        model.addAttribute("cliente", ClienteForm.vazio());
        return "cliente/formulario-cliente";
    }

    @PostMapping
    public String criarCliente(@Valid @ModelAttribute("cliente") ClienteForm clienteForm,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "cliente/formulario-cliente";
        }
        clienteService.criarCliente(clienteForm);
        redirectAttributes.addFlashAttribute("sucesso", "Cliente salvo com sucesso.");
        return "redirect:/clientes";
    }

    @GetMapping("/{id}/editar")
    public String editarCliente(@PathVariable("id") Long id,
            Model model) {
        Cliente cliente = clienteService.listarCliente(id);
        model.addAttribute("cliente", ClienteForm.de(cliente));
        model.addAttribute("clienteId", id);
        return "cliente/editar-cliente";
    }

    @PostMapping("/{id}")
    public String atualizarCliente(@PathVariable("id") Long id,
                                 @Valid @ModelAttribute("cliente") ClienteForm form,
                                 BindingResult result,
                                 Model model) {
        if (result.hasErrors()) {
            model.addAttribute("clienteId", id);
            return "cliente/editar-cliente";
        }
        clienteService.atualizarCliente(id, form);
        model.addAttribute("sucesso", "Cliente salvo com sucesso.");
        return "redirect:/clientes";
    }

    @GetMapping("/{id}")
    public String visualizarCliente(@PathVariable("id") Long id,
            Model model) {
        Cliente cliente = clienteService.listarCliente(id);
        model.addAttribute("cliente", cliente);
        return "cliente/visualizar-cliente";
    }

    @PostMapping("/{id}/excluir")
    public String deletarCliente(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            clienteService.deletarCliente(id);
            redirectAttributes.addFlashAttribute("sucesso", "Cliente excluído com sucesso.");
        } catch (IOException e) {
            log.error("Erro ao excluir os arquivos do cliente de id {}", id, e);
            redirectAttributes.addFlashAttribute("erro", "Não foi possível excluir o cliente. Tente novamente.");
        }
        return "redirect:/clientes";
    }
}
