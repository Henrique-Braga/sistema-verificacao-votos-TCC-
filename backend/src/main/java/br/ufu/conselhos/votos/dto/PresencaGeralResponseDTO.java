package br.ufu.conselhos.votos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Resposta da lista de presença da reunião (única, independente de pauta) —
 * ver {@link br.ufu.conselhos.votos.service.PresencaGeralService}.
 *
 * "pendencias" traz, em ordem, os identificadores (e-mail ou nome) de quem
 * apareceu na presença mas não é conselheiro cadastrado e ainda não tem
 * decisão manual - o front-end usa essa lista para abrir o mesmo pop-up de
 * validação usado no cruzamento de votos.
 *
 * <p>"onlineAgora" e "conselheirosOnlineAgora" só são preenchidos pela
 * resposta de {@link br.ufu.conselhos.votos.service.PresencaGeralService#importar}
 * - ficam {@code null} em qualquer outra chamada (buscar atual, adicionar
 * manual, remover), já que só uma importação de planilha traz a informação
 * de "quem está online agora" (coluna Atividade do relatório do Teams). O
 * front-end usa a não-nulidade desses campos pra decidir se mostra o pop-up
 * de quórum logo após a importação.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PresencaGeralResponseDTO {

    private int participantesAtivos;
    private int conselheirosOnline;
    private List<ParticipantePresencaDTO> participantes;
    private List<String> pendencias;
    private Integer onlineAgora;
    private Integer conselheirosOnlineAgora;
}
