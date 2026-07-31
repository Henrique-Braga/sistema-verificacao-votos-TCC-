import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ReuniaoService } from '../../core/services/reuniao.service';
import { VotanteService } from '../../core/services/votante.service';
import { PresencaGeralService } from '../../core/services/presenca-geral.service';
import { ConselheiroApto, Pauta, Reuniao, Votante } from '../../core/models/models';
import { StatusConselheiroApto, StatusReuniao } from '../../core/models/enums';
import { ToastService } from '../../shared/toast/toast.service';

type Subtab = 'reuniao' | 'pautas' | 'conselheiros';

/**
 * Tela 1 — Detalhes da Reunião.
 *
 * Reúne as três abas que preparam uma reunião antes da apuração:
 * Cadastrar Reunião, Cadastrar Pautas e Carregar Lista de Conselheiros.
 * Antes, essas responsabilidades ficavam espalhadas em telas separadas
 * (Votantes / Reuniões e Pautas) — foram unificadas aqui a pedido da
 * secretaria, para refletir o fluxo real de preparação de uma reunião.
 */
@Component({
  selector: 'app-detalhes-reuniao',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './detalhes-reuniao.component.html',
})
export class DetalhesReuniaoComponent implements OnInit {
  private reuniaoService = inject(ReuniaoService);
  private votanteService = inject(VotanteService);
  private presencaGeralService = inject(PresencaGeralService);
  private toastService = inject(ToastService);

  subtab: Subtab = 'reuniao';

  readonly statusReuniao = StatusReuniao;
  readonly statusConselheiroApto = StatusConselheiroApto;

  // ---- Cadastrar Reunião ----
  reunioes: Reuniao[] = [];
  carregandoReunioes = false;
  salvandoReuniao = false;

  readonly conselhos = ['CONSUN', 'CONGRAD', 'CONPEP', 'CONSEX', 'CONDIR — Instituto de Computação'];

  conselho = this.conselhos[0];
  data = '';
  horario = '';
  linkTeams = '';

  reuniaoExpandidaId: number | null = null;
  pautasDaReuniaoExpandida: Pauta[] = [];

  // ---- Cadastrar Pautas ----
  reuniaoParaPautasId: number | null = null;
  pautasDaReuniaoSelecionada: Pauta[] = [];
  carregandoPautas = false;
  salvandoPauta = false;
  novaPautaTitulo = '';
  novaPautaDescricao = '';

  // ---- Carregar Lista de Conselheiros (pertence à reunião selecionada abaixo - ver Javadoc
  // de Votante no back-end) + Conselheiros aptos por reunião, que reaproveita a mesma reunião ----
  reuniaoParaConselheirosId: number | null = null;
  votantes: Votante[] = [];
  carregandoVotantes = false;
  erroVotantes: string | null = null;
  mostrarFormManual = false;
  novoNome = '';
  novoEmail = '';

  conselheirosAptosDaReuniao: ConselheiroApto[] = [];
  carregandoConselheirosAptos = false;

  ngOnInit(): void {
    this.irParaSubtab('reuniao');
  }

  irParaSubtab(subtab: Subtab): void {
    this.subtab = subtab;
    if (subtab === 'reuniao' && this.reunioes.length === 0) {
      this.carregarReunioes();
    }
    if (subtab === 'pautas' && this.reunioes.length === 0) {
      this.carregarReunioes(() => this.selecionarPrimeiraReuniaoParaPautas());
    } else if (subtab === 'pautas' && this.reuniaoParaPautasId === null) {
      this.selecionarPrimeiraReuniaoParaPautas();
    }
    if (subtab === 'conselheiros' && this.reunioes.length === 0) {
      this.carregarReunioes(() => this.selecionarPrimeiraReuniaoParaConselheiros());
    } else if (subtab === 'conselheiros' && this.reuniaoParaConselheirosId === null) {
      this.selecionarPrimeiraReuniaoParaConselheiros();
    }
  }

  private selecionarPrimeiraReuniaoParaPautas(): void {
    const primeira = this.reunioes[0];
    if (primeira?.id) {
      this.selecionarReuniaoParaPautas(primeira.id);
    }
  }

  private selecionarPrimeiraReuniaoParaConselheiros(): void {
    const primeira = this.reunioes[0];
    if (primeira?.id) {
      this.selecionarReuniaoParaConselheiros(primeira.id);
    }
  }

  // ---- Cadastrar Reunião ----

  carregarReunioes(aoConcluir?: () => void): void {
    this.carregandoReunioes = true;
    this.reuniaoService.listar().subscribe({
      next: (reunioes) => {
        this.reunioes = reunioes;
        this.carregandoReunioes = false;
        aoConcluir?.();
      },
      error: () => {
        this.carregandoReunioes = false;
        this.toastService.mostrar(
          'Não foi possível carregar as reuniões. Verifique se o backend está em execução.'
        );
      },
    });
  }

  cancelarReuniao(): void {
    this.conselho = this.conselhos[0];
    this.data = '';
    this.horario = '';
    this.linkTeams = '';
  }

  salvarReuniao(): void {
    if (!this.conselho || !this.data || !this.horario) {
      this.toastService.mostrar('Preencha conselho, data e horário da reunião.');
      return;
    }
    this.salvandoReuniao = true;
    this.reuniaoService
      .criar({ conselho: this.conselho, data: this.data, horario: this.horario, linkTeams: this.linkTeams })
      .subscribe({
        next: () => {
          this.salvandoReuniao = false;
          this.toastService.mostrar(
            'Reunião cadastrada com sucesso. Vá até a aba "Cadastrar Pautas" para adicionar as pautas dela.'
          );
          this.cancelarReuniao();
          this.carregarReunioes();
        },
        error: () => {
          this.salvandoReuniao = false;
          this.toastService.mostrar('Erro ao salvar a reunião.');
        },
      });
  }

  verDetalhes(reuniao: Reuniao): void {
    if (!reuniao.id) {
      return;
    }
    if (this.reuniaoExpandidaId === reuniao.id) {
      this.reuniaoExpandidaId = null;
      this.pautasDaReuniaoExpandida = [];
      return;
    }
    this.reuniaoExpandidaId = reuniao.id;
    this.reuniaoService.listarPautas(reuniao.id).subscribe({
      next: (pautas) => {
        this.pautasDaReuniaoExpandida = pautas;
      },
      error: () => {
        this.toastService.mostrar('Erro ao carregar as pautas desta reunião.');
      },
    });
  }

  badgeStatus(status: StatusReuniao | undefined): { texto: string; classe: string } {
    switch (status) {
      case StatusReuniao.CONCLUIDA:
        return { texto: 'Concluída', classe: 'badge-verde' };
      case StatusReuniao.EM_ANDAMENTO:
        return { texto: 'Em andamento', classe: 'badge-azul' };
      case StatusReuniao.AGENDADA:
      default:
        return { texto: 'Agendada', classe: 'badge-amarelo' };
    }
  }

  // ---- Cadastrar Pautas ----

  selecionarReuniaoParaPautas(reuniaoId: number): void {
    this.reuniaoParaPautasId = reuniaoId;
    this.pautasDaReuniaoSelecionada = [];
    this.novaPautaTitulo = '';
    this.novaPautaDescricao = '';
    this.carregarPautas(reuniaoId);
  }

  private carregarPautas(reuniaoId: number): void {
    this.carregandoPautas = true;
    this.reuniaoService.listarPautas(reuniaoId).subscribe({
      next: (pautas) => {
        this.pautasDaReuniaoSelecionada = pautas;
        this.carregandoPautas = false;
      },
      error: () => {
        this.carregandoPautas = false;
        this.toastService.mostrar('Erro ao carregar as pautas desta reunião.');
      },
    });
  }

  adicionarPauta(): void {
    if (!this.reuniaoParaPautasId) {
      this.toastService.mostrar('Selecione uma reunião para adicionar a pauta.');
      return;
    }
    if (!this.novaPautaTitulo.trim()) {
      this.toastService.mostrar('Informe o título da pauta.');
      return;
    }
    this.salvandoPauta = true;
    this.reuniaoService
      .criarPauta(this.reuniaoParaPautasId, {
        titulo: this.novaPautaTitulo.trim(),
        descricao: this.novaPautaDescricao.trim(),
        ordem: this.pautasDaReuniaoSelecionada.length,
      })
      .subscribe({
        next: () => {
          this.salvandoPauta = false;
          this.novaPautaTitulo = '';
          this.novaPautaDescricao = '';
          this.toastService.mostrar('Pauta adicionada com sucesso.');
          this.carregarPautas(this.reuniaoParaPautasId as number);
        },
        error: () => {
          this.salvandoPauta = false;
          this.toastService.mostrar('Erro ao salvar a pauta.');
        },
      });
  }

  // ---- Carregar Lista de Conselheiros ----

  private carregarVotantes(reuniaoId: number): void {
    this.carregandoVotantes = true;
    this.votanteService.listar(reuniaoId).subscribe({
      next: (votantes) => {
        this.votantes = votantes;
        this.carregandoVotantes = false;
      },
      error: () => {
        this.erroVotantes =
          'Não foi possível carregar os conselheiros. Verifique se o backend está em execução em http://localhost:8080.';
        this.carregandoVotantes = false;
      },
    });
  }

  aoSelecionarArquivoVotantes(event: Event): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.[0];
    if (!arquivo || !this.reuniaoParaConselheirosId) {
      return;
    }
    this.votanteService.importarPlanilha(this.reuniaoParaConselheirosId, arquivo).subscribe({
      next: (votantes) => {
        this.votantes = votantes;
        this.toastService.mostrar(
          `Planilha carregada: ${votantes.length} conselheiro(s) identificado(s) e marcado(s) como válido(s) nesta reunião.`
        );
        input.value = '';
        this.atualizarConselheirosAptosSeSelecionado();
      },
      error: (err) => {
        this.toastService.mostrar(
          err?.error?.mensagem ?? 'Erro ao importar a planilha de conselheiros.'
        );
        input.value = '';
      },
    });
  }

  alternarFormManualVotante(): void {
    this.mostrarFormManual = !this.mostrarFormManual;
    this.novoNome = '';
    this.novoEmail = '';
  }

  adicionarVotanteManual(): void {
    if (!this.novoNome.trim() || !this.novoEmail.trim() || !this.reuniaoParaConselheirosId) {
      return;
    }
    this.votanteService
      .adicionarManual(this.reuniaoParaConselheirosId, { nome: this.novoNome.trim(), email: this.novoEmail.trim() })
      .subscribe({
        next: (votante) => {
          this.votantes = [...this.votantes, votante];
          this.toastService.mostrar(`${votante.nome} adicionado(a) à lista de conselheiros desta reunião.`);
          this.alternarFormManualVotante();
          this.atualizarConselheirosAptosSeSelecionado();
        },
        error: (err) => {
          this.toastService.mostrar(
            err?.error?.mensagem ?? 'Erro ao adicionar conselheiro manualmente.'
          );
        },
      });
  }

  /**
   * Remove o conselheiro só da lista DESTA reunião - nunca afeta outras reuniões (cada reunião
   * tem sua própria lista de conselheiros, ver Javadoc de Votante no back-end).
   */
  removerVotante(votante: Votante): void {
    if (!votante.id || !this.reuniaoParaConselheirosId) {
      return;
    }
    this.votanteService.remover(this.reuniaoParaConselheirosId, votante.id).subscribe({
      next: () => {
        this.votantes = this.votantes.filter((v) => v.id !== votante.id);
        this.toastService.mostrar(`${votante.nome} removido(a) da lista de conselheiros desta reunião.`);
        this.atualizarConselheirosAptosSeSelecionado();
      },
      error: () => {
        this.toastService.mostrar('Erro ao remover conselheiro.');
      },
    });
  }

  /**
   * Recarrega "Conselheiros aptos por reunião" depois de qualquer mudança na lista de
   * conselheiros desta reunião (adicionar manualmente, importar planilha, remover) - senão o
   * card fica com dado desatualizado. Isso importa em especial quando o e-mail cadastrado agora
   * já tinha alguma decisão manual registrada nesta reunião sob um nome diferente (ex.: alguém
   * validado via pop-up antes de virar conselheiro cadastrado) - só o recarregamento faz o
   * status "Cadastrado" (que tem prioridade) aparecer.
   */
  private atualizarConselheirosAptosSeSelecionado(): void {
    if (this.reuniaoParaConselheirosId) {
      this.carregarConselheirosAptos(this.reuniaoParaConselheirosId);
    }
  }

  exportarListaVotantes(): void {
    let csv = 'nome,email\n';
    this.votantes.forEach((v) => {
      csv += `${v.nome},${v.email}\n`;
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `conselheiros_reuniao_${this.reuniaoParaConselheirosId}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    this.toastService.mostrar('Lista de conselheiros exportada.');
  }

  // ---- Conselheiros aptos por reunião ----

  /**
   * Combina a lista de conselheiros cadastrada acima (já específica desta reunião) com quem
   * foi validado ou negado pela secretaria especificamente NESTA reunião, via pop-up de
   * validação (na presença ou nos votos, em Processar Votos e Presenças). Antes vivia numa aba
   * "Conselheiros Aptos" separada, dentro de Processar Votos e Presenças — foi trazida para cá
   * porque é, na prática, um retrato da lista de conselheiros acima, cruzado com as decisões.
   */
  selecionarReuniaoParaConselheiros(reuniaoId: number): void {
    this.reuniaoParaConselheirosId = reuniaoId;
    this.mostrarFormManual = false;
    this.votantes = [];
    this.erroVotantes = null;
    this.carregarVotantes(reuniaoId);
    this.conselheirosAptosDaReuniao = [];
    this.carregarConselheirosAptos(reuniaoId);
  }

  private carregarConselheirosAptos(reuniaoId: number): void {
    this.carregandoConselheirosAptos = true;
    this.presencaGeralService.listarConselheirosAptos(reuniaoId).subscribe({
      next: (lista) => {
        this.conselheirosAptosDaReuniao = lista;
        this.carregandoConselheirosAptos = false;
      },
      error: () => {
        this.carregandoConselheirosAptos = false;
        this.toastService.mostrar('Erro ao carregar os conselheiros aptos desta reunião.');
      },
    });
  }

  baixarConselheirosAptosCsv(): void {
    if (!this.reuniaoParaConselheirosId) {
      return;
    }
    if (this.conselheirosAptosDaReuniao.length === 0) {
      this.toastService.mostrar('Nenhum conselheiro apto para baixar ainda.');
      return;
    }
    this.presencaGeralService.exportarConselheirosAptosCsv(this.reuniaoParaConselheirosId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `reuniao_${this.reuniaoParaConselheirosId}_conselheiros_aptos.csv`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        this.toastService.mostrar('Lista de conselheiros aptos baixada com sucesso.');
      },
      error: () => this.toastService.mostrar('Erro ao gerar a lista de conselheiros aptos.'),
    });
  }
}
