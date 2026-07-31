package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.ParticipanteReuniao;
import br.ufu.conselhos.votos.model.enums.OrigemParticipante;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Uma linha da lista de presença (viva) da reunião — ver {@link br.ufu.conselhos.votos.service.PresencaGeralService}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipantePresencaDTO {

    private Long id;
    private String identificador;
    private String nomeExibicao;
    private OrigemParticipante origem;

    /** true se este participante conta como conselheiro apto a votar (calculado ao vivo). */
    private boolean apto;

    /** true quando o identificador ainda não tem nenhuma decisão/cadastro - dispara o pop-up de validação. */
    private boolean pendente;

    /**
     * Está online segundo a última planilha/relatório de presença que
     * mencionava esta pessoa (coluna "Atividade" do relatório do Teams) -
     * ver {@link ParticipanteReuniao#getOnline()}.
     */
    private Boolean online;

    private LocalDateTime dataRegistro;

    public static ParticipantePresencaDTO de(ParticipanteReuniao p, boolean apto, boolean pendente) {
        return new ParticipantePresencaDTO(
            p.getId(), p.getIdentificador(), p.getNomeExibicao(), p.getOrigem(),
            apto, pendente, p.getOnline(), p.getDataRegistro());
    }
}
