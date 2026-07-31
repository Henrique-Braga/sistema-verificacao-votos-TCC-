package br.ufu.conselhos.votos.model.enums;

/**
 * Status de uma linha da "Lista de conselheiros aptos" (ver
 * {@link br.ufu.conselhos.votos.service.PresencaGeralService#listarConselheirosAptos}) —
 * uma lista de controle da secretaria, reunião a reunião, combinando quem já
 * é conselheiro cadastrado (Tela 1) com quem foi incluído (ou negado) durante
 * ESTA reunião especificamente, via pop-up de validação (presença ou votos).
 */
public enum StatusConselheiroApto {

    /** Consta na lista de conselheiros cadastrada (Tela 1) — sempre apto, em qualquer reunião. */
    CADASTRADO,

    /** Não é conselheiro cadastrado, mas foi validado pela secretaria nesta reunião (pop-up). */
    VALIDADO,

    /**
     * Não é conselheiro cadastrado e foi negado pela secretaria nesta reunião
     * (pop-up) — aparece aqui só para controle da secretaria; não conta como apto.
     */
    NEGADO;

    public boolean isApto() {
        return this == CADASTRADO || this == VALIDADO;
    }
}
