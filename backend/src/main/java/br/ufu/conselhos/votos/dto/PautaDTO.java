package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.Pauta;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PautaDTO {

    private Long id;

    private Long reuniaoId;

    @NotBlank(message = "O titulo da pauta e' obrigatorio")
    private String titulo;

    private String descricao;

    private int ordem;

    public static PautaDTO de(Pauta p) {
        return new PautaDTO(p.getId(), p.getReuniao().getId(), p.getTitulo(), p.getDescricao(), p.getOrdem());
    }
}
