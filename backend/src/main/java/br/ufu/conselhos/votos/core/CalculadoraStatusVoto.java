package br.ufu.conselhos.votos.core;

import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;

/**
 * Coracao do sistema: calcula o status de validacao de um voto, dado:
 *   1) se o e-mail esta na lista de votantes cadastrada (reconhecido);
 *   2) se ha uma decisao manual da secretaria valendo para TODA a reuniao;
 *   3) se ha uma decisao manual da secretaria valendo so para ESTA pauta.
 *
 * Esta classe e' deliberadamente isolada de Spring/JPA/qualquer framework -
 * e' pura logica de negocio, o que permite testa-la de forma unitaria e
 * exaustiva sem subir contexto nenhum (e', por sinal, o motivo pelo qual foi
 * possivel verificar seu comportamento com "java" puro nesta sessao, mesmo
 * sem acesso a repositorios de dependencias no momento da implementacao).
 *
 * Regra de precedencia (nessa ordem):
 *   reconhecido-na-lista  >  decisao-para-a-reuniao-toda  >  decisao-so-desta-pauta  >  pendente
 */
public final class CalculadoraStatusVoto {

    private CalculadoraStatusVoto() {
        // utilitaria - nao deve ser instanciada
    }

    /**
     * @param reconhecidoNaListaDeVotantes true se o e-mail do voto consta na
     *                                     lista de votantes cadastrada (Tela 1).
     * @param decisaoReuniao               decisao manual (VALIDAR/NEGAR) que vale para
     *                                     toda a reuniao, ou null se nao houver nenhuma.
     * @param decisaoPauta                 decisao manual (VALIDAR/NEGAR) que vale so
     *                                     para a pauta atual, ou null se nao houver nenhuma.
     */
    public static StatusValidacao calcular(boolean reconhecidoNaListaDeVotantes,
                                            TipoDecisao decisaoReuniao,
                                            TipoDecisao decisaoPauta) {

        if (reconhecidoNaListaDeVotantes) {
            return StatusValidacao.RECONHECIDO;
        }

        if (decisaoReuniao == TipoDecisao.VALIDAR) {
            return StatusValidacao.VALIDADO_REUNIAO;
        }
        if (decisaoReuniao == TipoDecisao.NEGAR) {
            return StatusValidacao.NEGADO_REUNIAO;
        }

        if (decisaoPauta == TipoDecisao.VALIDAR) {
            return StatusValidacao.VALIDADO_PAUTA;
        }
        if (decisaoPauta == TipoDecisao.NEGAR) {
            return StatusValidacao.NEGADO_PAUTA;
        }

        return StatusValidacao.PENDENTE;
    }

    /**
     * Sobrecarga de conveniencia que recebe o escopo e o tipo de uma unica
     * decisao manual encontrada (ou nenhuma), usada pelos servicos que
     * consultam o repositorio de DecisaoManual.
     */
    public static StatusValidacao calcular(boolean reconhecidoNaListaDeVotantes,
                                            EscopoDecisao escopoEncontrado,
                                            TipoDecisao decisaoEncontrada) {
        TipoDecisao decisaoReuniao = escopoEncontrado == EscopoDecisao.REUNIAO ? decisaoEncontrada : null;
        TipoDecisao decisaoPauta = escopoEncontrado == EscopoDecisao.PAUTA ? decisaoEncontrada : null;
        return calcular(reconhecidoNaListaDeVotantes, decisaoReuniao, decisaoPauta);
    }
}
