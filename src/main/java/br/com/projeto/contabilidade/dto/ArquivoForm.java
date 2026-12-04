package br.com.projeto.contabilidade.dto;

import br.com.projeto.contabilidade.model.Arquivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ArquivoForm (
        @NotNull(message = "Escolha o cliente.")
        Long clienteId,

        @NotBlank(message = "Informe o apelido do arquivo.")
        @Size(max = 255, message = "O apelido pode ter no máximo 255 caracteres.")
        String apelidoArquivo
) {
    public static ArquivoForm vazio() {
        return new ArquivoForm(null, "");
    }

    public static ArquivoForm de(Arquivo arquivo) {
        return new ArquivoForm(arquivo.getCliente().getId(), arquivo.getApelidoArquivo());
    }
}