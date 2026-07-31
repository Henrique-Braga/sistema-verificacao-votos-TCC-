package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.Votante;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotanteDTO {

    private Long id;

    private Long reuniaoId;

    @NotBlank(message = "O nome e' obrigatorio")
    private String nome;

    @NotBlank(message = "O e-mail e' obrigatorio")
    @Email(message = "E-mail invalido")
    private String email;

    private boolean ativo;

    public static VotanteDTO de(Votante v) {
        return new VotanteDTO(v.getId(), v.getReuniao().getId(), v.getNome(), v.getEmail(), v.isAtivo());
    }
}
