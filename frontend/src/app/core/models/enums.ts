/**
 * Enums espelhando exatamente os enums Java do backend
 * (br.ufu.conselhos.votos.model.enums.*), para manter o contrato
 * de API consistente entre front e back.
 */

export enum StatusValidacao {
  RECONHECIDO = 'RECONHECIDO',
  VALIDADO_PAUTA = 'VALIDADO_PAUTA',
  NEGADO_PAUTA = 'NEGADO_PAUTA',
  VALIDADO_REUNIAO = 'VALIDADO_REUNIAO',
  NEGADO_REUNIAO = 'NEGADO_REUNIAO',
  PENDENTE = 'PENDENTE',
}

export enum TipoDecisao {
  VALIDAR = 'VALIDAR',
  NEGAR = 'NEGAR',
}

export enum EscopoDecisao {
  PAUTA = 'PAUTA',
  REUNIAO = 'REUNIAO',
}

export enum StatusReuniao {
  AGENDADA = 'AGENDADA',
  EM_ANDAMENTO = 'EM_ANDAMENTO',
  CONCLUIDA = 'CONCLUIDA',
}

export enum OrigemParticipante {
  PLANILHA = 'PLANILHA',
  VOTO = 'VOTO',
  MANUAL = 'MANUAL',
}

export enum OrigemVoto {
  PLANILHA = 'PLANILHA',
  MANUAL = 'MANUAL',
}

/** Espelha StatusConselheiroApto — status de uma linha da "Lista de conselheiros aptos" de uma reunião. */
export enum StatusConselheiroApto {
  CADASTRADO = 'CADASTRADO',
  VALIDADO = 'VALIDADO',
  NEGADO = 'NEGADO',
}
