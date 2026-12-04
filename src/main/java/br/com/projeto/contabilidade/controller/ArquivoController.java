package br.com.projeto.contabilidade.controller;

import br.com.projeto.contabilidade.dto.ArquivoForm;
import br.com.projeto.contabilidade.model.Arquivo;
import br.com.projeto.contabilidade.service.ArquivoService;
import br.com.projeto.contabilidade.service.ClienteService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.thymeleaf.util.StringUtils;

@Controller
@RequestMapping("/arquivos")
public class ArquivoController {

    private static final Logger log = LoggerFactory.getLogger(ArquivoController.class);

    private final ArquivoService arquivoService;
    private final ClienteService clienteService;

    public ArquivoController(ArquivoService arquivoService, ClienteService clienteService) {
        this.arquivoService = arquivoService;
        this.clienteService = clienteService;
    }

    @GetMapping()
    public String listarArquivos(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            Model model) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Arquivo> arquivosPage;

        if (!StringUtils.isEmptyOrWhitespace(search)) {
            arquivosPage = arquivoService.listarArquivosPorNomeCliente(search, pageable);
        } else {
            arquivosPage = arquivoService.listarArquivosPaginacao(pageable);
        }

        model.addAttribute("arquivos", arquivosPage.getContent());
        model.addAttribute("totalPages", arquivosPage.getTotalPages());
        model.addAttribute("totalItems", arquivosPage.getTotalElements());
        model.addAttribute("currentPage", page);
        model.addAttribute("size", size);
        model.addAttribute("search", search);
        return "arquivo/listar-arquivo";
    }

    @GetMapping("/novo")
    public String formularioArquivos(Model model) {
        model.addAttribute("arquivo", ArquivoForm.vazio());
        model.addAttribute("clientes", clienteService.listarClientes());
        return "arquivo/formulario-arquivo";
    }

    @PostMapping
    public String criarArquivo(@Valid @ModelAttribute("arquivo") ArquivoForm form,
                                BindingResult result,
                                @RequestParam(value = "file", required = false) MultipartFile file,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (file == null || file.isEmpty()) {
            result.reject("pdf.obrigatorio", "Escolha um arquivo PDF.");
        }
        if (result.hasErrors()) {
            model.addAttribute("clientes", clienteService.listarClientes());
            return "arquivo/formulario-arquivo";
        }
        try {
            arquivoService.criarArquivo(form, file);
            redirectAttributes.addFlashAttribute("sucesso", "Arquivo salvo com sucesso.");
        } catch (IOException e) {
            log.error("Erro ao salvar o arquivo {}", file.getOriginalFilename(), e);
            redirectAttributes.addFlashAttribute("erro", "Não foi possível salvar o arquivo. Tente novamente.");
        }
        return "redirect:/arquivos";
    }

    @GetMapping("/{id}/editar")
    public String editarArquivos(@PathVariable("id") Long id,
                                 Model model) {
        Arquivo arquivo = arquivoService.listarArquivoPorId(id);
        model.addAttribute("arquivo", ArquivoForm.de(arquivo));
        prepararTelaDeEdicao(arquivo, model);
        return "arquivo/editar-arquivo";
    }

    @PostMapping("/{id}")
    public String atualizarArquivo(@PathVariable("id") Long id,
                                   @Valid @ModelAttribute("arquivo") ArquivoForm form,
                                   BindingResult result,
                                   @RequestParam(value = "file", required = false) MultipartFile file,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            prepararTelaDeEdicao(arquivoService.listarArquivoPorId(id), model);
            return "arquivo/editar-arquivo";
        }
        try {
            arquivoService.atualizarArquivo(id, form, file);
            redirectAttributes.addFlashAttribute("sucesso", "Arquivo salvo com sucesso.");
        } catch (IOException e) {
            log.error("Erro ao atualizar o arquivo de id {}", id, e);
            redirectAttributes.addFlashAttribute("erro", "Não foi possível salvar o arquivo. Tente Novamente");
        }
        return "redirect:/arquivos";
    }

    @GetMapping("/{id}")
    public String visualizarArquivos(@PathVariable("id") Long id,
            Model model) {
        Arquivo arquivo = arquivoService.listarArquivoPorId(id);
        model.addAttribute("arquivo", arquivo);
        return "arquivo/visualizar-arquivo";
    }

    @PostMapping("/{id}/excluir")
    public String deletarArquivos(@PathVariable("id") Long id,
            RedirectAttributes redirectAttributes) {
        try {
            arquivoService.deletarArquivo(id);
            redirectAttributes.addFlashAttribute("sucesso", "Arquivo excluído com sucesso.");
        } catch (IOException e) {
            log.error("Erro ao excluir o arquivo de id {}", id, e);
            redirectAttributes.addFlashAttribute("erro", "Não foi possível excluir o arquivo. Tente novamente.");
        }
        return "redirect:/arquivos";
    }

    @GetMapping("/{id}/pdf")
    public void visualizarPdf(@PathVariable("id") Long id, HttpServletResponse response) throws IOException {
        Arquivo arquivo = arquivoService.listarArquivoPorId(id);
        Path filePath = Paths.get(arquivo.getCaminhoArquivo());

        if (Files.exists(filePath)) {
            response.setContentType("application/pdf");
            ContentDisposition disposicao = ContentDisposition.inline()
                    .filename(arquivo.getNomeArquivo(), StandardCharsets.UTF_8)
                    .build();
            response.setHeader("Content-Disposition", disposicao.toString());
            Files.copy(filePath, response.getOutputStream());
            response.getOutputStream().flush();
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Arquivo não encontrado");
        }
    }

    private void prepararTelaDeEdicao(Arquivo arquivoAtual, Model model) {
        model.addAttribute("arquivoAtual", arquivoAtual);
        model.addAttribute("clientes", clienteService.listarClientes());
    }
}
