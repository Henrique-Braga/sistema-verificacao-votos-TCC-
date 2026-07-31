package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.VotoChatAgregado;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma linha da aba "Votos do chat": só a opção e a quantidade de pessoas que
 * votaram assim pelo chat da reunião - sem identificar quem, ao contrário do
 * voto manual individual (ver {@link VotoManualRequestDTO}).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoChatDTO {

    @NotBlank(message = "A opção é obrigatória")
    private String opcao;

    private int quantidade;

    public static VotoChatDTO de(VotoChatAgregado v) {
        return new VotoChatDTO(v.getOpcao(), v.getQuantidade());
    }
}
