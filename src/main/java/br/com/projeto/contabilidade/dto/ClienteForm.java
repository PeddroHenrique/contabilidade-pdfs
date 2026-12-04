package br.com.projeto.contabilidade.dto;

import br.com.projeto.contabilidade.model.Cliente;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteForm(
        @NotBlank(message = "Informe o nome do cliente.")
        @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres.")
        String nome
) {
    public static ClienteForm vazio() {
        return new ClienteForm("");
    }

    public static ClienteForm de(Cliente cliente) {
        return new ClienteForm(cliente.getNome());
    }
}
