import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EscopoDecisao, TipoDecisao } from '../../core/models/enums';

export interface RespostaModalValidacao {
  decisao: TipoDecisao;
  escopo: EscopoDecisao;
}

/**
 * Pop-up de validação de participante não reconhecido (Processar Votos e
 * Presenças → Apuração de Votação e → Lista de Presença — reaproveitado nas
 * duas abas, já que as duas compartilham a mesma fila de decisões da
 * secretaria).
 *
 * O identificador pode ser um e-mail (voto vindo da planilha, sempre; ou
 * participante de presença com e-mail) ou um nome (participante de presença
 * sem e-mail, ou voto/presença cadastrado na mão só com nome) — o texto do
 * pop-up se adapta a qual dos dois é o caso.
 *
 * Réplica fiel do modal do mockup aprovado, incluindo o checkbox
 * "Aplicar esta decisão a todas as pautas restantes desta reunião" —
 * a funcionalidade central solicitada para o caso do "integrante atrasado".
 * O checkbox vem marcado por padrão (a maioria das decisões tende a valer
 * para a reunião inteira), mas a secretaria pode desmarcá-lo para limitar a
 * decisão só à pauta atual.
 *
 * Também reaproveitado pela checagem de presença GERAL da reunião (sem
 * pauta associada) — nesse caso não existe "esta pauta" para restringir a
 * decisão, então o caller passa {@link somenteReuniao}, que esconde o
 * checkbox e sempre emite escopo REUNIAO.
 */
@Component({
  selector: 'app-modal-validacao',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="modal-overlay" *ngIf="email">
      <div class="modal">
        <h3>{{ ehEmail() ? 'E-mail não reconhecido' : 'Participante não reconhecido' }}</h3>
        <p>
          O sistema encontrou {{ ehEmail() ? 'um voto de um e-mail' : 'alguém' }} que
          <strong>não consta</strong> na lista de conselheiros cadastrada para este conselho.
        </p>
        <div class="email-box">{{ email }}</div>
        <p>
          {{ ehEmail() ? 'O voto' : 'O registro' }} <strong>não será bloqueado</strong> — cabe à
          secretaria validar ou negar se esta pessoa deve ser considerada conselheiro(a) apto(a) a
          votar, na apuração final da pauta.
        </p>
        <ng-container *ngIf="!somenteReuniao">
          <label class="modal-checkbox-label">
            <input type="checkbox" [(ngModel)]="aplicarReuniaoToda" name="aplicarReuniaoToda" />
            <span>Aplicar esta decisão a todas as pautas restantes desta reunião</span>
          </label>
          <p class="field-hint" style="margin:0 0 4px 26px;">
            Se marcado, este {{ ehEmail() ? 'e-mail' : 'nome' }} não vai gerar um novo alerta nas
            próximas pautas desta mesma reunião — a decisão fica valendo (validada ou negada) para
            toda a sessão. Se deixado desmarcado, a validação vale só para esta pauta.
          </p>
        </ng-container>
        <p class="field-hint" style="margin:14px 0 4px;" *ngIf="somenteReuniao">
          Esta checagem não está presa a uma pauta específica, então a decisão vale para toda a
          reunião (todas as pautas, inclusive as futuras).
        </p>
        <div class="modal-actions">
          <button class="btn btn-ghost" (click)="responder(tipoDecisao.NEGAR)">Negar</button>
          <button class="btn btn-primary" (click)="responder(tipoDecisao.VALIDAR)">
            Validar
          </button>
        </div>
      </div>
    </div>
  `,
})
export class ModalValidacaoComponent {
  @Input() email: string | null = null;
  /** true quando não há pauta associada (checagem de presença geral da reunião) — esconde o checkbox e força escopo REUNIAO. */
  @Input() somenteReuniao = false;
  @Output() resposta = new EventEmitter<RespostaModalValidacao>();

  aplicarReuniaoToda = true;
  protected readonly tipoDecisao = TipoDecisao;

  ehEmail(): boolean {
    return !!this.email && this.email.includes('@');
  }

  responder(decisao: TipoDecisao): void {
    const escopo = this.somenteReuniao || this.aplicarReuniaoToda ? EscopoDecisao.REUNIAO : EscopoDecisao.PAUTA;
    this.aplicarReuniaoToda = true;
    this.resposta.emit({ decisao, escopo });
  }
}
