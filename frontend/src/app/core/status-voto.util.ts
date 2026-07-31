import { StatusValidacao } from './models/enums';

/**
 * Tradução de StatusValidacao (backend) para os badges da Tela 2 (Processar Votos e Presenças), replicando
 * exatamente os textos e cores do mockup aprovado (ver CalculadoraStatusVoto
 * no backend para a lógica de precedência que gera cada status).
 */
export interface BadgeInfo {
  texto: string;
  classe: string; // classe CSS .badge-*
}

export function badgeReconhecimento(status: StatusValidacao): BadgeInfo {
  return status === StatusValidacao.RECONHECIDO
    ? { texto: 'Na lista', classe: 'badge-azul' }
    : { texto: 'Fora da lista', classe: 'badge-amarelo' };
}

export function badgeStatusVoto(status: StatusValidacao): BadgeInfo {
  switch (status) {
    case StatusValidacao.RECONHECIDO:
      return { texto: 'Válido', classe: 'badge-verde' };
    case StatusValidacao.VALIDADO_PAUTA:
      return { texto: 'Válido (aprovado manualmente nesta pauta)', classe: 'badge-verde' };
    case StatusValidacao.NEGADO_PAUTA:
      return { texto: 'Negado nesta pauta', classe: 'badge-vermelho' };
    case StatusValidacao.VALIDADO_REUNIAO:
      return { texto: 'Válido (aprovado para toda a reunião)', classe: 'badge-verde' };
    case StatusValidacao.NEGADO_REUNIAO:
      return { texto: 'Negado para toda a reunião', classe: 'badge-vermelho' };
    case StatusValidacao.PENDENTE:
    default:
      return { texto: 'Aguardando validação', classe: 'badge-amarelo' };
  }
}

export function isValido(status: StatusValidacao): boolean {
  return (
    status === StatusValidacao.RECONHECIDO ||
    status === StatusValidacao.VALIDADO_PAUTA ||
    status === StatusValidacao.VALIDADO_REUNIAO
  );
}

export function isNegado(status: StatusValidacao): boolean {
  return status === StatusValidacao.NEGADO_PAUTA || status === StatusValidacao.NEGADO_REUNIAO;
}

export function isPendente(status: StatusValidacao): boolean {
  return status === StatusValidacao.PENDENTE;
}
