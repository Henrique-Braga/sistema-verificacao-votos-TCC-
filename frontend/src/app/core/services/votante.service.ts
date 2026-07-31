import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from '../api-base';
import { Votante } from '../models/models';

/**
 * Tela 1 (Detalhes da Reunião), aba "Carregar Lista de Conselheiros". Espelha VotanteController.
 *
 * A lista de conselheiros pertence a UMA reunião específica - por isso todo método aqui exige
 * um `reuniaoId` (ver Javadoc do back-end em `Votante`/`VotanteService`).
 */
@Injectable({ providedIn: 'root' })
export class VotanteService {
  private http = inject(HttpClient);
  private base(reuniaoId: number): string {
    return `${API_BASE}/reunioes/${reuniaoId}/votantes`;
  }

  listar(reuniaoId: number): Observable<Votante[]> {
    return this.http.get<Votante[]>(this.base(reuniaoId));
  }

  importarPlanilha(reuniaoId: number, arquivo: File): Observable<Votante[]> {
    const formData = new FormData();
    formData.append('arquivo', arquivo);
    return this.http.post<Votante[]>(`${this.base(reuniaoId)}/importar`, formData);
  }

  adicionarManual(reuniaoId: number, votante: Pick<Votante, 'nome' | 'email'>): Observable<Votante> {
    return this.http.post<Votante>(this.base(reuniaoId), { ...votante, ativo: true });
  }

  remover(reuniaoId: number, id: number): Observable<void> {
    return this.http.delete<void>(`${this.base(reuniaoId)}/${id}`);
  }
}
