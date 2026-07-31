package br.ufu.conselhos.votos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma linha da "lista de votação" de uma pauta - dentre os conselheiros
 * aptos a votar NESTA pauta especificamente (cadastrados ou validados via
 * pop-up, na presença ou nos votos), o voto de cada um, ou "não votou" - ver
 * {@link br.ufu.conselhos.votos.service.PresencaGeralService#listarVotacaoPorPauta}.
 *
 * <p>"votou" cruza a lista de conselheiros aptos com {@code VotoImportado}
 * desta pauta: alguém apto a votar (esteve presente/reconhecido) mas sem
 * linha de voto entra aqui com {@code votou = false} e {@code voto = null}.
 *
 * <p>"online" reflete o último status conhecido de presença desta pessoa
 * (coluna "Atividade" da última planilha de presença importada que a
 * mencionava - ver {@link br.ufu.conselhos.votos.model.ParticipanteReuniao#getOnline()}),
 * {@code null} quando nunca apareceu numa planilha de presença com essa
 * informação (ex.: só consta como conselheiro cadastrado, ainda sem
 * presença registrada). O cruzamento "online = true" + "votou = false" é o
 * principal controle desta lista: identifica quem está presente na reunião
 * mas ainda não votou nesta pauta.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LinhaVotacaoDTO {

    private String identificador;
    private String nomeExibicao;
    private boolean votou;

    /** Texto do voto (ex.: "Sim"/"Não"/nome de candidato), ou null quando {@code votou} é false. */
    private String voto;

    /** Está online agora (última planilha de presença importada), ou null se nunca apareceu numa planilha de presença. */
    private Boolean online;
}
