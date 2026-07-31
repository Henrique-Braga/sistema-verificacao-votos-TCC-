package br.ufu.conselhos.votos.model.enums;

/**
 * Como um participante entrou na lista de presença da reunião.
 * Puramente informativo (para auditoria) - nao afeta o calculo de
 * "conselheiro apto", que e' sempre feito ao vivo via
 * {@link br.ufu.conselhos.votos.service.ReconhecimentoVotanteService}.
 */
public enum OrigemParticipante {
    /** Veio da planilha/relatório de presença importado. */
    PLANILHA,
    /** Apareceu porque votou em alguma pauta (planilha de votos ou voto manual), mas não estava na lista de presença. */
    VOTO,
    /** Adicionado manualmente pela secretaria. */
    MANUAL
}
