package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.RegistroPresenca;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegistroPresencaDTO {

    private Long id;
    private Long pautaId;
    private String pautaTitulo;

    /** Total de participantes na planilha de presença (conselheiros + convidados/outros). */
    private int participantesAtivos;

    /** Quantos dos participantes são conselheiros cadastrados (têm direito a voto). */
    private int conselheirosOnline;

    private LocalDateTime horarioRegistro;

    public static RegistroPresencaDTO de(RegistroPresenca r) {
        return new RegistroPresencaDTO(
            r.getId(),
            r.getPauta().getId(),
            r.getPauta().getTitulo(),
            r.getParticipantesAtivos(),
            r.getConselheirosOnline(),
            r.getHorarioRegistro()
        );
    }
}
