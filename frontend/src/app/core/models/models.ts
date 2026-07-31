import {
  EscopoDecisao,
  OrigemParticipante,
  OrigemVoto,
  StatusConselheiroApto,
  StatusReuniao,
  StatusValidacao,
  TipoDecisao,
} from './enums';

/**
 * Espelha VotanteDTO (Detalhes da Reunião → Carregar Lista de Conselheiros).
 * Pertence a UMA reunião específica (`reuniaoId`) - cada reunião tem sua própria lista.
 */
export interface Votante {
  id?: number;
  reuniaoId?: number;
  nome: string;
  email: string;
  ativo: boolean;
}

/** Espelha ReuniaoDTO (Detalhes da Reunião → Cadastrar Reunião). */
export interface Reuniao {
  id?: number;
  conselho: string;
  data: string; // ISO yyyy-MM-dd
  horario: string; // HH:mm
  linkTeams?: string;
  status?: StatusReuniao;
  quantidadePautas?: number;
}

/** Espelha PautaDTO (Detalhes da Reunião → Cadastrar Pautas / seletor de Processar Votos e Presenças). */
export interface Pauta {
  id?: number;
  reuniaoId: number;
  titulo: string;
  descricao?: string;
  ordem: number;
}

/**
 * Espelha VotoResultadoDTO — uma linha da tabela "Resultado do cruzamento"
 * (Processar Votos e Presenças → Apuração de Votação).
 * "voto" é o texto da resposta como veio na planilha — pode ser uma deliberação
 * (Sim/Não/Abstenção) ou, numa pauta de eleição, o nome de um candidato. O
 * sistema não restringe os valores possíveis de voto.
 */
export interface VotoResultado {
  id: number;
  email: string;
  voto: string;
  status: StatusValidacao;
  foraDaLista: boolean;
  origem: OrigemVoto;
}

/** Espelha ImportarVotosResponseDTO — resposta da importação da planilha de votos. */
export interface ImportarVotosResponse {
  resultado: VotoResultado[];
  pendencias: string[];
}

/**
 * Espelha DecisaoRequestDTO — corpo enviado pelo pop-up de validação.
 * "email" é, na verdade, um identificador: e-mail (votos, sempre; presença,
 * quando disponível) ou nome normalizado (participante de presença sem e-mail).
 */
export interface DecisaoRequest {
  email: string;
  decisao: TipoDecisao;
  escopo: EscopoDecisao;
}

/** Espelha VotoManualRequestDTO — cadastro na mão do voto de alguém que não veio na planilha (ex.: chat). */
export interface VotoManualRequest {
  email?: string;
  nome?: string;
  voto: string;
}

/**
 * Espelha RegistroPresencaDTO — o retrato numérico de presença de UMA pauta
 * específica (Processar Votos e Presenças → Lista de Presença → "Histórico
 * de presença por pauta"), recalculado a partir da lista de presença única
 * da reunião ({@link PresencaGeral}) sempre que algo relevante muda para
 * aquela pauta. "participantesAtivos" é o total de participantes da lista
 * naquele momento (conselheiros + convidados/outros); "conselheirosOnline"
 * é quantos desses participantes são conselheiros cadastrados (têm direito
 * a voto).
 */
export interface RegistroPresenca {
  id: number;
  pautaId: number;
  pautaTitulo: string;
  participantesAtivos: number;
  conselheirosOnline: number;
  horarioRegistro: string; // ISO LocalDateTime
}

/** Espelha ParticipantePresencaDTO — uma linha da lista de presença viva da reunião. */
export interface ParticipantePresenca {
  id: number;
  identificador: string;
  nomeExibicao: string;
  origem: OrigemParticipante;
  apto: boolean;
  pendente: boolean;
  /** Online segundo a última planilha de presença importada que mencionava esta pessoa (null = nunca informado). */
  online: boolean | null;
  dataRegistro: string;
}

/** Espelha ParticipanteManualRequestDTO — adicionar manualmente alguém à presença. */
export interface ParticipanteManualRequest {
  identificador: string;
}

/**
 * Espelha PresencaGeralResponseDTO — a lista de presença da reunião: uma
 * lista só, independente de pauta (pode ser consultada a qualquer momento,
 * mesmo antes de a primeira pauta ser cadastrada ou votada).
 *
 * "onlineAgora"/"conselheirosOnlineAgora" só vêm preenchidos na resposta de
 * `importar(...)` (relatório do Teams com coluna Atividade) — em qualquer
 * outra chamada (buscar atual, adicionar manual, remover) ficam
 * `undefined`/`null`. O front-end usa isso pra decidir se mostra o pop-up de
 * quórum logo após a importação.
 */
export interface PresencaGeral {
  participantesAtivos: number;
  conselheirosOnline: number;
  participantes: ParticipantePresenca[];
  pendencias: string[];
  onlineAgora?: number | null;
  conselheirosOnlineAgora?: number | null;
}

/**
 * Espelha ConselheiroAptoDTO — uma linha da "Lista de conselheiros aptos" de
 * uma reunião: conselheiros cadastrados (Tela 1) + quem foi validado/negado
 * especificamente nesta reunião via pop-up (presença ou votos).
 */
export interface ConselheiroApto {
  identificador: string;
  nomeExibicao: string;
  status: StatusConselheiroApto;
}

/** Espelha VotoChatDTO — uma linha da aba "Votos do chat" (contagem agregada, sem identificar quem votou). */
export interface VotoChat {
  opcao: string;
  quantidade: number;
}

/** Espelha ResumoOpcaoDTO — uma linha da tabela/gráfico "quantidade de votos por opção" de uma pauta. */
export interface ResumoOpcao {
  opcao: string;
  votosApurados: number;
  votosChat: number;
  total: number;
}

/**
 * Espelha LinhaVotacaoDTO — uma linha da "lista de votação" de uma pauta:
 * dentre os conselheiros aptos a votar nesta pauta, o voto de cada um, ou
 * "não votou" (apto, mas sem voto registrado aqui). O cruzamento
 * "online = true" + "votou = false" é o principal controle desta lista.
 */
export interface LinhaVotacao {
  identificador: string;
  nomeExibicao: string;
  votou: boolean;
  voto: string | null;
  online: boolean | null;
}
