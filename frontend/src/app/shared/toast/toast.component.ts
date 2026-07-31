import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ToastService } from './toast.service';

/** Notificação flutuante no canto inferior direito (ver .toast em styles.css). */
@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="toast" *ngIf="toastService.mensagem$ | async as mensagem">
      {{ mensagem }}
    </div>
  `,
})
export class ToastComponent {
  protected toastService = inject(ToastService);
}
