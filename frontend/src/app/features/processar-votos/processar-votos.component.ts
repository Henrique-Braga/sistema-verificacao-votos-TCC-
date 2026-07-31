import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CruzamentoService } from '../../core/services/cruzamento.service';
import { PresencaGeralService } from '../../core/services/presenca-geral.service';
import { ReuniaoService } from '../../core/services/reuniao.service';
import {
  ConselheiroApto,
  LinhaVotacao,
  ParticipantePresenca,
  Pauta,
  Reuniao,
  PresencaGeral,
  RegistroPresenca,
  ResumoOpcao,
  VotoChat,
  VotoResultado,
} from '../../core/models/models';
import { EscopoDecisao, StatusConselheiroApto, TipoDecisao } from '../../core/models/enums';
import { ToastService } from '../../shared/toast/toast.service';
import {
  badgeReconhecimento,
  badgeStatusVoto,
  isNegado,
  isPendente,
  isValido,
} from '../../core/status-voto.util';
import { ModalValidacaoComponent, RespostaModalValidacao } from '../../shared/modal-validacao/modal-validacao.component';

type Subtab = 'votos' | 'presenca';

/** De onde veio a pendência que está abrindo o pop-up de validação agora. */
type OrigemModal = 'voto' | 'presenca';

/** Coluna pela qual a tabela "Lista de votação" pode ser ordenada pelas setas do cabeçalho. */
type CampoOrdenacaoVotacao = 'nome' | 'presenca' | 'voto';

/**
 * Tela 2 — Processar Votos e Presenças (Apuração de Votação + Lista de Presença).
 * Os votos do chat são cadastrados dentro da própria aba "Apuração de Votação",
 * logo abaixo do cadastro manual de voto individual - não é mais uma aba separada.
 *
 * A presença é UMA lista só por reunião (não uma por pauta) - ver Javadoc de
 * PresencaGeralService no backend. Cada pauta guarda só um retrato numérico
 * (`RegistroPresenca` — "Histórico de presença por pauta" abaixo), recalculado
 * a partir dessa lista sempre que algo relevante acontece pra aquela pauta.
 */
@Component({
  selector: 'app-processar-votos',
  standalone: true,
  imports: [CommonModule, FormsModule, ModalValidacaoComponent],
  templateUrl: './processar-votos.component.html',
})
export class ProcessarVotosComponent implements OnInit {
  private reuniaoService = inject(ReuniaoService);
  private cruzamentoService = inject(CruzamentoService);
  private presencaService = inject(PresencaGeralService);
  private toastService = inject(ToastService);

  reunioes: Reuniao[] = [];
  pautas: Pauta[] = [];
  reuniaoSelecionadaId: number | null = null;
  pautaSelecionadaId: number | null = null;

  subtab: Subtab = 'votos';

  // ---- Apuração de Votação ----
  resultado: VotoResultado[] = [];
  mostrarResultado = false;
  filaPendencias: string[] = [];
  emailModal: string | null = null;
  /** Não é `private` porque o template usa para decidir se o pop-up esconde o checkbox de escopo (presença não tem pauta pra restringir a decisão). */
  origemModal: OrigemModal = 'voto';

  mostrarFormVotoManual = false;
  manualEmail = '';
  manualNome = '';
  manualVoto = '';

  // ---- Resumo por opção (tabela + gráfico) ----
  resumoOpcoes: ResumoOpcao[] = [];

  // ---- Lista de votação (conselheiros aptos nesta pauta x voto/não-voto) ----
  listaVotacao: LinhaVotacao[] = [];

  // ---- Votos do chat ----
  itensChat: VotoChat[] = [];
  salvandoChat = false;

  // ---- Lista de Presença (uma lista só por reunião) ----
  presenca: PresencaGeral | null = null;
  filaPendenciasPresenca: string[] = [];

  /**
   * Pop-up de quórum mostrado logo após importar uma planilha de presença
   * que traz a coluna "Atividade" (relatório do Teams) — quantas pessoas
   * estão online NESTE MOMENTO e quantas delas já são conselheiros
   * (cadastrados ou validados manualmente). Só aparece quando o backend
   * devolve esses números (`onlineAgora`/`conselheirosOnlineAgora` não
   * nulos) — planilhas simples, sem coluna de atividade, não abrem o pop-up.
   *
   * Prioridade: o(s) pop-up(s) de validação (pessoas novas trazidas por esta
   * importação, que a secretaria precisa confirmar/negar como conselheiro)
   * sempre aparecem PRIMEIRO. `mostrarPopupOnline` só vira `true` depois que a
   * fila de validação desta importação (`filaPendenciasPresenca`) estiver
   * vazia — controlado por {@link popupOnlinePendente}.
   *
   * {@link popupOnlineAgora}/{@link popupConselheirosOnlineAgora} NÃO são copiados da resposta
   * da importação no momento do upload - esse valor ficaria desatualizado assim que a secretaria
   * validasse alguém como conselheiro pelo(s) pop-up(s) de validação que aparecem antes deste
   * (era exatamente esse o bug: o pop-up de quórum chegou a mostrar "0 conselheiros online"
   * mesmo com gente recém-validada e online na tabela logo abaixo). Em vez disso, são
   * recalculados em {@link abrirPopupOnlineSePendente}, na hora exata em que o pop-up é aberto -
   * a essa altura `this.presenca` já reflete todas as validações feitas nos pop-ups anteriores.
   */
  mostrarPopupOnline = false;
  popupOnlineAgora = 0;
  popupConselheirosOnlineAgora = 0;
  private popupOnlinePendente = false;

  // ---- Histórico de presença por pauta (retrato numérico, não identidades) ----
  presencaHistorico: RegistroPresenca[] = [];

  // ---- Lista de conselheiros aptos (cadastrados + validados/negados nesta reunião) ----
  conselheirosAptos: ConselheiroApto[] = [];

  readonly badgeReconhecimento = badgeReconhecimento;
  readonly badgeStatusVoto = badgeStatusVoto;
  readonly isPendente = isPendente;
  readonly statusConselheiroApto = StatusConselheiroApto;

  ngOnInit(): void {
    this.reuniaoService.listar().subscribe({
      next: (reunioes) => {
        this.reunioes = reunioes;
        const primeiraReuniao = reunioes[0];
        if (primeiraReuniao?.id) {
          this.selecionarReuniao(primeiraReuniao.id);
        }
      },
      error: () => {
        this.toastService.mostrar(
          'Não foi possível carregar as reuniões. Verifique se o backend está em execução.'
        );
      },
    });
  }

  selecionarReuniao(reuniaoId: number): void {
    this.reuniaoSelecionadaId = reuniaoId;
    this.pautas = [];
    this.pautaSelecionadaId = null;
    this.mostrarResultado = false;
    this.resultado = [];
    this.presenca = null;
    this.filaPendenciasPresenca = [];
    this.conselheirosAptos = [];

    this.reuniaoService.listarPautas(reuniaoId).subscribe({
      next: (pautas) => {
        this.pautas = pautas;
        const primeiraPauta = pautas[0];
        if (primeiraPauta?.id) {
          this.mudarPauta(primeiraPauta.id);
        }
      },
      error: () => this.toastService.mostrar('Erro ao carregar as pautas desta reunião.'),
    });

    this.carregarPresencaHistorico(reuniaoId);
    this.carregarPresenca(reuniaoId);
    this.carregarConselheirosAptos(reuniaoId);
  }

  mudarPauta(pautaId: number): void {
    this.pautaSelecionadaId = pautaId;
    this.mostrarResultado = false;
    this.resultado = [];
    this.resumoOpcoes = [];
    this.itensChat = [];
    this.listaVotacao = [];

    // Se esta pauta já teve uma planilha de votos importada anteriormente, o
    // resultado persistido é recarregado (o backend guarda o cruzamento por pauta).
    this.cruzamentoService.listar(pautaId).subscribe({
      next: (resultado) => {
        this.resultado = resultado;
        this.mostrarResultado = resultado.length > 0;
      },
      error: () => undefined,
    });

    this.carregarResumo(pautaId);
  }

  aoTrocarPauta(pautaId: number): void {
    this.mudarPauta(pautaId);
    this.toastService.mostrar(
      'Pauta alterada. Carregue a planilha de votos desta pauta para iniciar um novo cruzamento.'
    );
  }

  irParaSubtab(subtab: Subtab): void {
    this.subtab = subtab;
  }

  // ---- Apuração de Votação ----

  aoSelecionarArquivoVotos(event: Event): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.[0];
    if (!arquivo || !this.pautaSelecionadaId) {
      return;
    }
    const pautaId = this.pautaSelecionadaId;
    this.cruzamentoService.importar(pautaId, arquivo).subscribe({
      next: (resposta) => {
        this.resultado = resposta.resultado;
        this.mostrarResultado = true;
        this.toastService.mostrar('Planilha de votos carregada. Cruzando com a lista de conselheiros…');
        input.value = '';

        this.carregarResumo(pautaId);
        // Quem votou entra na presença (e o retrato desta pauta é recalculado no backend).
        if (this.reuniaoSelecionadaId) {
          this.carregarPresenca(this.reuniaoSelecionadaId);
        }
        this.carregarPresencaHistoricoSilencioso();

        if (resposta.pendencias.length > 0) {
          this.filaPendencias = [...resposta.pendencias];
          this.abrirProximoPendente();
        }
      },
      error: (err) => {
        this.toastService.mostrar(err?.error?.mensagem ?? 'Erro ao importar a planilha de votos.');
        input.value = '';
      },
    });
  }

  private abrirProximoPendente(): void {
    if (this.filaPendencias.length > 0) {
      this.origemModal = 'voto';
      this.emailModal = this.filaPendencias.shift() ?? null;
      return;
    }
    this.abrirProximoPendentePresenca();
  }

  private abrirProximoPendentePresenca(): void {
    if (this.filaPendenciasPresenca.length === 0) {
      // Fila de validação zerada: se havia um pop-up de quórum esperando (desta ou de uma
      // importação de presença anterior ainda não exibida), agora é a vez dele aparecer.
      this.abrirPopupOnlineSePendente();
      return;
    }
    this.origemModal = 'presenca';
    this.emailModal = this.filaPendenciasPresenca.shift() ?? null;
  }

  /**
   * Mostra o pop-up de quórum se houver um pendente e nenhum outro pop-up estiver na frente.
   * Recalcula os números na hora (a partir de `this.presenca`, já atualizado por qualquer
   * validação feita nos pop-ups anteriores) em vez de usar um valor capturado no momento do
   * upload - ver Javadoc de {@link popupOnlineAgora} para o bug que isso evita.
   */
  private abrirPopupOnlineSePendente(): void {
    if (this.popupOnlinePendente && !this.emailModal) {
      const participantes = this.presenca?.participantes ?? [];
      this.popupOnlineAgora = participantes.filter((p) => p.online === true).length;
      this.popupConselheirosOnlineAgora = participantes.filter((p) => p.online === true && p.apto).length;
      this.mostrarPopupOnline = true;
      this.popupOnlinePendente = false;
    }
  }

  revisar(email: string): void {
    this.origemModal = 'voto';
    this.emailModal = email;
  }

  revisarPresenca(identificador: string): void {
    this.origemModal = 'presenca';
    this.emailModal = identificador;
  }

  responderModal(resposta: RespostaModalValidacao): void {
    const email = this.emailModal;
    const origemAtual = this.origemModal;
    if (!email) {
      this.emailModal = null;
      return;
    }

    if (origemAtual === 'presenca') {
      if (!this.reuniaoSelecionadaId) {
        this.emailModal = null;
        return;
      }
      const reuniaoId = this.reuniaoSelecionadaId;
      this.presencaService
        .registrarDecisao(reuniaoId, { email, decisao: resposta.decisao, escopo: resposta.escopo })
        .subscribe({
          next: (presenca) => {
            this.presenca = presenca;
            this.emailModal = null;
            this.toastService.mostrar(
              resposta.decisao === TipoDecisao.VALIDAR
                ? `${email} validado(a) manualmente pela secretaria (decisão válida para toda a reunião).`
                : `${email} negado(a) pela secretaria (decisão válida para toda a reunião).`
            );
            // Decisão é sempre da reunião toda: pode afetar votos/pendências já
            // carregados da pauta atualmente selecionada, e o histórico por pauta.
            if (this.pautaSelecionadaId) {
              this.carregarResumo(this.pautaSelecionadaId);
            }
            this.carregarPresencaHistoricoSilencioso();
            this.abrirProximoPendente();
          },
          error: () => {
            this.toastService.mostrar('Erro ao registrar a decisão da secretaria.');
            this.emailModal = null;
          },
        });
      return;
    }

    if (!this.pautaSelecionadaId) {
      this.emailModal = null;
      return;
    }
    const pautaId = this.pautaSelecionadaId;
    this.cruzamentoService
      .registrarDecisao(pautaId, {
        email,
        decisao: resposta.decisao,
        escopo: resposta.escopo,
      })
      .subscribe({
        next: (resultado) => {
          this.resultado = resultado;
          this.emailModal = null;

          const escopoTexto =
            resposta.escopo === EscopoDecisao.REUNIAO
              ? 'válida para todas as pautas desta reunião'
              : 'válida só para esta pauta';
          this.toastService.mostrar(
            resposta.decisao === TipoDecisao.VALIDAR
              ? `${email} validado(a) manualmente pela secretaria (decisão ${escopoTexto}).`
              : `${email} negado(a) pela secretaria (decisão ${escopoTexto}).`
          );

          this.carregarResumo(pautaId);
          this.carregarPresencaHistoricoSilencioso();
          this.abrirProximoPendente();
        },
        error: () => {
          this.toastService.mostrar('Erro ao registrar a decisão da secretaria.');
          this.emailModal = null;
        },
      });
  }

  /**
   * Contador acima da tabela de resultado do cruzamento. Os votos do chat
   * (contagem agregada, sem identidade — aba "Votos do chat") também são
   * considerados válidos, então entram na soma de "válidos" aqui, mesmo não
   * aparecendo como linha individual na tabela (não há e-mail/nome pra
   * mostrar). Isso mantém este contador consistente com o total já mostrado
   * na tabela "Quantidade de votos por opção" (`votosApurados + votosChat`).
   */
  contadorResultado(): string {
    const validosPlanilha = this.resultado.filter((v) => isValido(v.status)).length;
    const negados = this.resultado.filter((v) => isNegado(v.status)).length;
    const pendentes = this.resultado.filter((v) => isPendente(v.status)).length;
    const votosChat = this.resumoOpcoes.reduce((soma, r) => soma + r.votosChat, 0);
    const totalValidos = validosPlanilha + votosChat;
    const detalheChat = votosChat > 0 ? ` (${validosPlanilha} da planilha + ${votosChat} do chat)` : '';
    return (
      `${totalValidos} válidos${detalheChat} · ${negados} negados` +
      (pendentes ? ` · ${pendentes} pendentes` : '')
    );
  }

  /**
   * Total de votos válidos desta pauta (planilha + chat) — mesmo número usado em
   * {@link contadorResultado}, exposto à parte para os cartões de resumo da apuração.
   */
  totalVotosValidos(): number {
    const validosPlanilha = this.resultado.filter((v) => isValido(v.status)).length;
    const votosChat = this.resumoOpcoes.reduce((soma, r) => soma + r.votosChat, 0);
    return validosPlanilha + votosChat;
  }

  totalVotosNegados(): number {
    return this.resultado.filter((v) => isNegado(v.status)).length;
  }

  baixarPlanilhaValidada(): void {
    if (!this.pautaSelecionadaId) {
      return;
    }
    const pautaId = this.pautaSelecionadaId;
    this.cruzamentoService.exportarValidadosCsv(pautaId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `pauta_${pautaId}_votos_validados.csv`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        this.toastService.mostrar('Planilha de votos validados baixada com sucesso.');
      },
      error: () => this.toastService.mostrar('Erro ao gerar a planilha de votos validados.'),
    });
  }

  // ---- Voto manual (ex.: alguém que votou pelo chat) ----

  alternarFormVotoManual(): void {
    this.mostrarFormVotoManual = !this.mostrarFormVotoManual;
    this.manualEmail = '';
    this.manualNome = '';
    this.manualVoto = '';
  }

  registrarVotoManual(): void {
    if (!this.pautaSelecionadaId) {
      return;
    }
    if (!this.manualEmail.trim() && !this.manualNome.trim()) {
      this.toastService.mostrar('Informe o e-mail (se souber) ou ao menos o nome da pessoa que votou.');
      return;
    }
    if (!this.manualVoto.trim()) {
      this.toastService.mostrar('Informe o voto desta pessoa.');
      return;
    }
    const pautaId = this.pautaSelecionadaId;
    this.cruzamentoService
      .registrarVotoManual(pautaId, {
        email: this.manualEmail.trim() || undefined,
        nome: this.manualNome.trim() || undefined,
        voto: this.manualVoto.trim(),
      })
      .subscribe({
        next: (resultado) => {
          this.resultado = resultado;
          this.mostrarResultado = true;
          this.toastService.mostrar('Voto cadastrado manualmente com sucesso.');
          this.alternarFormVotoManual();
          this.carregarResumo(pautaId);
          if (this.reuniaoSelecionadaId) {
            this.carregarPresenca(this.reuniaoSelecionadaId);
          }
          this.carregarPresencaHistoricoSilencioso();
        },
        error: (err) => {
          this.toastService.mostrar(err?.error?.mensagem ?? 'Erro ao cadastrar o voto manual.');
        },
      });
  }

  // ---- Resumo por opção (tabela + gráfico) ----

  private carregarResumo(pautaId: number): void {
    this.cruzamentoService.resumo(pautaId).subscribe({
      next: (resumo) => {
        this.resumoOpcoes = resumo;
        this.carregarChatForm();
      },
      error: () => undefined,
    });
    this.carregarListaVotacao(pautaId);
  }

  maiorTotalResumo(): number {
    return Math.max(1, ...this.resumoOpcoes.map((r) => r.total));
  }

  // ---- Lista de votação (conselheiros aptos nesta pauta x voto/não-voto) ----

  /** Coluna e direção de ordenação atualmente aplicadas à tabela "Lista de votação". */
  ordenacaoListaVotacao: { campo: CampoOrdenacaoVotacao; direcao: 'asc' | 'desc' } | null = null;

  private carregarListaVotacao(pautaId: number): void {
    this.cruzamentoService.listarVotacao(pautaId).subscribe({
      next: (lista) => (this.listaVotacao = lista),
      error: () => undefined,
    });
  }

  /**
   * O controle principal desta lista é "quem está online e não votou" (útil pra secretaria
   * cobrar o voto de quem ainda está na reunião) — por isso aparece primeiro no contador,
   * mesmo com o total de votaram/não votaram também disponível. Só considera quem está
   * online agora, já que é isso que a tabela abaixo exibe (ver {@link listaVotacaoExibida}).
   */
  contadorListaVotacao(): string {
    const online = this.listaVotacaoExibida();
    const votaram = online.filter((l) => l.votou).length;
    const naoVotaram = online.length - votaram;
    return `${naoVotaram} online sem votar · ${votaram} online e votaram`;
  }

  contarOnlineSemVotar(): number {
    return this.listaVotacao.filter((l) => l.online === true && !l.votou).length;
  }

  /**
   * Lista de votação exibida na tabela: só quem está ONLINE agora (offline ou nunca visto
   * numa planilha com coluna Atividade não aparece aqui) — pedido explícito da secretaria,
   * já que o interesse principal é acompanhar quem ainda está na reunião. Aplica a ordenação
   * de coluna escolhida pelas setas do cabeçalho; sem ordenação escolhida, mantém a ordem que
   * já vem do backend (quem não votou primeiro, depois por nome).
   */
  listaVotacaoExibida(): LinhaVotacao[] {
    const online = this.listaVotacao.filter((l) => l.online === true);
    if (!this.ordenacaoListaVotacao) {
      return online;
    }
    const { campo, direcao } = this.ordenacaoListaVotacao;
    const sinal = direcao === 'asc' ? 1 : -1;
    return [...online].sort(
      (a, b) => this.valorOrdenacaoVotacao(a, campo).localeCompare(this.valorOrdenacaoVotacao(b, campo)) * sinal
    );
  }

  ordenarListaVotacao(campo: CampoOrdenacaoVotacao, direcao: 'asc' | 'desc'): void {
    this.ordenacaoListaVotacao = { campo, direcao };
  }

  ordenacaoListaVotacaoAtiva(campo: CampoOrdenacaoVotacao, direcao: 'asc' | 'desc'): boolean {
    return this.ordenacaoListaVotacao?.campo === campo && this.ordenacaoListaVotacao?.direcao === direcao;
  }

  private valorOrdenacaoVotacao(l: LinhaVotacao, campo: CampoOrdenacaoVotacao): string {
    switch (campo) {
      case 'nome':
        return l.nomeExibicao.toLowerCase();
      case 'presenca':
        return l.online === true ? '0-online' : l.online === false ? '1-offline' : '2-desconhecido';
      case 'voto':
        return l.votou ? (l.voto ?? '').toLowerCase() : 'zzz-nao-votou';
      default:
        return '';
    }
  }

  /** Quantos conselheiros aptos nesta pauta já votaram — numerador do cartão-resumo da apuração. */
  totalConselheirosVotaram(): number {
    return this.listaVotacao.filter((l) => l.votou).length;
  }

  /** Total de conselheiros aptos a votar nesta pauta (cadastrados ou validados via pop-up). */
  totalConselheirosAptosNestaPauta(): number {
    return this.listaVotacao.length;
  }

  percentual(valor: number): number {
    return Math.round((valor / this.maiorTotalResumo()) * 100);
  }

  // ---- Votos do chat ----

  private carregarChatForm(): void {
    this.itensChat = this.resumoOpcoes.map((r) => ({ opcao: r.opcao, quantidade: r.votosChat }));
  }

  adicionarOpcaoChat(): void {
    this.itensChat = [...this.itensChat, { opcao: '', quantidade: 0 }];
  }

  removerOpcaoChat(index: number): void {
    this.itensChat = this.itensChat.filter((_, i) => i !== index);
  }

  salvarChat(): void {
    if (!this.pautaSelecionadaId) {
      return;
    }
    const pautaId = this.pautaSelecionadaId;
    const itens = this.itensChat.filter((i) => i.opcao.trim().length > 0);
    this.salvandoChat = true;
    this.cruzamentoService.salvarChat(pautaId, itens).subscribe({
      next: () => {
        this.salvandoChat = false;
        this.toastService.mostrar('Votos do chat salvos com sucesso.');
        this.carregarResumo(pautaId);
      },
      error: () => {
        this.salvandoChat = false;
        this.toastService.mostrar('Erro ao salvar os votos do chat.');
      },
    });
  }

  // ---- Lista de Presença (uma lista só por reunião) ----

  private carregarPresenca(reuniaoId: number): void {
    this.presencaService.buscarAtual(reuniaoId).subscribe({
      next: (presenca) => (this.presenca = presenca),
      error: () => undefined,
    });
  }

  aoSelecionarArquivoPresenca(event: Event): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.[0];
    if (!arquivo || !this.reuniaoSelecionadaId) {
      return;
    }
    const reuniaoId = this.reuniaoSelecionadaId;
    this.presencaService.importar(reuniaoId, arquivo).subscribe({
      next: (presenca) => {
        this.presenca = presenca;
        input.value = '';
        this.carregarPresencaHistoricoSilencioso();

        if (presenca.onlineAgora != null) {
          // Relatório do Teams com coluna Atividade — sinaliza que o pop-up de quórum deve
          // aparecer, mas só depois que a secretaria confirmar/negar quem esta importação trouxe
          // de novo (o pop-up de validação tem prioridade). Os números exibidos são recalculados
          // na hora de abrir o pop-up (ver {@link abrirPopupOnlineSePendente}), não copiados
          // daqui - a essa altura ainda não refletem as validações que estão por vir.
          this.popupOnlinePendente = true;
        } else {
          this.toastService.mostrar(
            `Presença atualizada: ${presenca.participantesAtivos} participante(s) na lista ` +
              `(${presenca.conselheirosOnline} conselheiro(s) com direito a voto).`
          );
        }

        if (presenca.pendencias.length > 0) {
          this.filaPendenciasPresenca = [...presenca.pendencias];
          if (!this.emailModal) {
            this.abrirProximoPendentePresenca();
          }
        } else {
          // Ninguém novo pra validar nesta importação: já pode mostrar o pop-up de quórum
          // (a menos que outro pop-up de validação, de uma ação anterior, ainda esteja na tela).
          this.abrirPopupOnlineSePendente();
        }
      },
      error: (err) => {
        this.toastService.mostrar(err?.error?.mensagem ?? 'Erro ao importar a planilha de presença.');
        input.value = '';
      },
    });
  }

  fecharPopupOnline(): void {
    this.mostrarPopupOnline = false;
  }

  removerParticipantePresenca(participante: ParticipantePresenca): void {
    if (!this.reuniaoSelecionadaId) {
      return;
    }
    this.presencaService.remover(this.reuniaoSelecionadaId, participante.id).subscribe({
      next: (presenca) => {
        this.presenca = presenca;
        this.toastService.mostrar(`${participante.nomeExibicao} removido(a) da lista de presença.`);
        this.carregarPresencaHistoricoSilencioso();
      },
      error: () => this.toastService.mostrar('Erro ao remover participante da lista de presença.'),
    });
  }

  /**
   * Baixa a lista de presença ATUAL (nominal) da reunião — reflete qualquer
   * remoção já feita pela secretaria. Diferente de {@link baixarPlanilhaPresenca},
   * que baixa o histórico de CONTAGENS por pauta, não os nomes.
   */
  baixarListaPresenca(): void {
    if (!this.presenca || this.presenca.participantes.length === 0) {
      this.toastService.mostrar('Nenhum participante na lista de presença para baixar ainda.');
      return;
    }
    let csv = 'nome,identificador,origem,online,apto_a_votar,pendente,data_registro\n';
    this.presenca.participantes.forEach((p) => {
      const nomeEscapado = p.nomeExibicao.replace(/"/g, '""');
      const dataRegistro = new Date(p.dataRegistro).toLocaleString('pt-BR');
      const online = p.online === null ? '' : p.online;
      csv += `"${nomeEscapado}","${p.identificador}",${p.origem},${online},${p.apto},${p.pendente},"${dataRegistro}"\n`;
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `lista_presenca_reuniao_${this.reuniaoSelecionadaId}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    this.toastService.mostrar('Lista de presença atual baixada com sucesso.');
  }

  // ---- Histórico de presença por pauta (retrato numérico, não identidades) ----

  private carregarPresencaHistorico(reuniaoId: number): void {
    this.reuniaoService.listarPresenca(reuniaoId).subscribe({
      next: (historico) => (this.presencaHistorico = historico),
      error: () => undefined,
    });
  }

  /**
   * Recarrega o histórico por pauta e a "Lista de conselheiros aptos" sem mexer em mais nada —
   * usado depois de qualquer ação que possa ter atualizado o retrato numérico de alguma pauta
   * ou uma decisão manual (validar/negar) da secretaria.
   */
  private carregarPresencaHistoricoSilencioso(): void {
    if (this.reuniaoSelecionadaId) {
      this.carregarPresencaHistorico(this.reuniaoSelecionadaId);
      this.carregarConselheirosAptos(this.reuniaoSelecionadaId);
    }
  }

  // ---- Lista de conselheiros aptos (cadastrados + validados/negados nesta reunião) ----

  private carregarConselheirosAptos(reuniaoId: number): void {
    this.presencaService.listarConselheirosAptos(reuniaoId).subscribe({
      next: (lista) => (this.conselheirosAptos = lista),
      error: () => undefined,
    });
  }

  /**
   * Total de conselheiros aptos nesta reunião: cadastrados (Tela 1) + validados via
   * pop-up nesta reunião (negados não contam) — usado como denominador tanto do tile
   * ao vivo "Conselheiros online agora" ({@link conselheirosOnlineAgora}) quanto dos
   * tiles históricos por pauta abaixo. Antes do incremento por pop-up, esse total era
   * sempre igual ao número de conselheiros cadastrados; agora pode ser maior, se
   * alguém foi validado manualmente nesta reunião.
   */
  totalConselheirosAptos(): number {
    return this.conselheirosAptos.filter((c) => c.status !== this.statusConselheiroApto.NEGADO).length;
  }

  /**
   * Quantos conselheiros com direito a voto estão ONLINE AGORA, segundo a última planilha
   * de presença importada (coluna Atividade) — cálculo ao vivo a partir da lista de presença
   * atual, não de um retrato salvo de quando uma pauta foi votada. É o número que fica ao
   * lado da lista de presença viva (tabela acima), diferente dos tiles do histórico por
   * pauta logo abaixo, que são sobre o passado.
   */
  conselheirosOnlineAgora(): number {
    return (this.presenca?.participantes ?? []).filter((p) => p.online === true && p.apto).length;
  }

  mediaParticipantesAtivos(): number | string {
    if (this.presencaHistorico.length === 0) {
      return '—';
    }
    const soma = this.presencaHistorico.reduce((s, p) => s + p.participantesAtivos, 0);
    return Math.round(soma / this.presencaHistorico.length);
  }

  /** Média de conselheiros aptos (direito a voto) por pauta, ao longo do histórico da reunião. */
  mediaConselheirosAptos(): number | string {
    if (this.presencaHistorico.length === 0) {
      return '—';
    }
    const soma = this.presencaHistorico.reduce((s, p) => s + p.conselheirosOnline, 0);
    return Math.round(soma / this.presencaHistorico.length);
  }

  ultimaParticipantesAtivos(): number | string {
    return this.presencaHistorico[0]?.participantesAtivos ?? '—';
  }

  baixarPlanilhaPresenca(): void {
    if (this.presencaHistorico.length === 0) {
      this.toastService.mostrar('Nenhum registro de presença para baixar ainda.');
      return;
    }
    let csv = 'pauta,horario_registro,conselheiros_online,participantes_ativos\n';
    this.presencaHistorico.forEach((p) => {
      const horario = new Date(p.horarioRegistro).toLocaleString('pt-BR');
      const pautaEscapada = p.pautaTitulo.replace(/"/g, '""');
      csv += `"${pautaEscapada}","${horario}",${p.conselheirosOnline},${p.participantesAtivos}\n`;
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `presenca_reuniao_${this.reuniaoSelecionadaId}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    this.toastService.mostrar('Planilha de presença baixada com sucesso.');
  }
}
