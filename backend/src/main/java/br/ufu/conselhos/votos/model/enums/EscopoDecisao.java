package br.ufu.conselhos.votos.model.enums;

/**
 * Escopo de uma decisao manual da secretaria sobre um e-mail nao reconhecido:
 *   - PAUTA:    a decisao vale so para a pauta em que foi tomada.
 *   - REUNIAO:  a decisao vale para todas as pautas restantes da mesma reuniao
 *               (opcao "Aplicar esta decisao a todas as pautas restantes desta
 *               reuniao", marcada pela secretaria no pop-up de validacao).
 */
public enum EscopoDecisao {
    PAUTA,
    REUNIAO
}
