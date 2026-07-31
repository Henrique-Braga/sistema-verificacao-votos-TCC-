package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.model.enums.StatusReuniao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReuniaoDTO {

    private Long id;

    @NotBlank(message = "O conselho e' obrigatorio")
    private String conselho;

    @NotNull(message = "A data e' obrigatoria")
    private LocalDate data;

    @NotNull(message = "O horario e' obrigatorio")
    private LocalTime horario;

    private String linkTeams;

    private StatusReuniao status;

    private int quantidadePautas;

    public static ReuniaoDTO de(Reuniao r) {
        ReuniaoDTO dto = new ReuniaoDTO();
        dto.setId(r.getId());
        dto.setConselho(r.getConselho());
        dto.setData(r.getData());
        dto.setHorario(r.getHorario());
        dto.setLinkTeams(r.getLinkTeams());
        dto.setStatus(r.getStatus());
        dto.setQuantidadePautas(r.getPautas() == null ? 0 : r.getPautas().size());
        return dto;
    }
}
