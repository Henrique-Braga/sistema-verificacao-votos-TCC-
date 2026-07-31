package br.ufu.conselhos.votos.model.enums;

/**
 * Status final de um voto importado, depois de cruzar com a lista de votantes
 * e aplicar eventuais decisoes manuais da secretaria.
 *
 * Corresponde exatamente aos badges mostrados na tela "Verificacao de Pauta"
 * do mockup aprovado:
 *   - RECONHECIDO           -> "Valido" (e-mail ja estava na lista de votantes)
 *   - VALIDADO_PAUTA        -> "Valido (aprovado manualmente nesta pauta)"
 *   - NEGADO_PAUTA          -> "Negado nesta pauta"
 *   - VALIDADO_REUNIAO      -> "Valido (aprovado para toda a reuniao)"
 *   - NEGADO_REUNIAO        -> "Negado para toda a reuniao"
 *   - PENDENTE              -> "Aguardando validacao" (dispara o pop-up na secretaria)
 */
public enum StatusValidacao {
    RECONHECIDO,
    VALIDADO_PAUTA,
    NEGADO_PAUTA,
    VALIDADO_REUNIAO,
    NEGADO_REUNIAO,
    PENDENTE;

    /** Um voto conta como valido na apuracao final da pauta? */
    public boolean isValido() {
        return this == RECONHECIDO || this == VALIDADO_PAUTA || this == VALIDADO_REUNIAO;
    }

    /** Um voto foi negado explicitamente pela secretaria? */
    public boolean isNegado() {
        return this == NEGADO_PAUTA || this == NEGADO_REUNIAO;
    }

    /** Ainda depende de uma decisao da secretaria (deve disparar o pop-up)? */
    public boolean isPendente() {
        return this == PENDENTE;
    }
}
