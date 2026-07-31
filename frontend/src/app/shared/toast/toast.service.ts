import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

/**
 * Serviço simples de notificação "toast" (canto inferior direito),
 * replicando `mostrarToast()` do mockup aprovado.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {
  private mensagemSubject = new BehaviorSubject<string | null>(null);
  readonly mensagem$ = this.mensagemSubject.asObservable();

  private timer: ReturnType<typeof setTimeout> | undefined;

  mostrar(mensagem: string, duracaoMs = 3800): void {
    this.mensagemSubject.next(mensagem);
    if (this.timer) {
      clearTimeout(this.timer);
    }
    this.timer = setTimeout(() => this.mensagemSubject.next(null), duracaoMs);
  }
}
