import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from '../api-base';
import { ConselheiroApto, DecisaoRequest, ParticipanteManualRequest, PresencaGeral } from '../models/models';

/**
 * Checagem de presença GERAL da reunião (independente de pauta). Espelha
 * PresencaGeralController — rotas em /api/reunioes/{reuniaoId}/presenca-geral.
 */
@Injectable({ providedIn: 'root' })
export class PresencaGeralService {
  private http = inject(HttpClient);

  private base(reuniaoId: number): string {
    return `${API_BASE}/reunioes/${reuniaoId}/presenca-geral`;
  }

  importar(reuniaoId: number, arquivo: File): Observable<PresencaGeral> {
    const formData = new FormData();
    formData.append('arquivo', arquivo);
    return this.http.post<PresencaGeral>(`${this.base(reuniaoId)}/importar`, formData);
  }

  buscarAtual(reuniaoId: number): Observable<PresencaGeral> {
    return this.http.get<PresencaGeral>(this.base(reuniaoId));
  }

  adicionarManual(reuniaoId: number, identificador: string): Observable<PresencaGeral> {
    const body: ParticipanteManualRequest = { identificador };
    return this.http.post<PresencaGeral>(`${this.base(reuniaoId)}/participantes`, body);
  }

  remover(reuniaoId: number, participanteId: number): Observable<PresencaGeral> {
    return this.http.delete<PresencaGeral>(`${this.base(reuniaoId)}/participantes/${participanteId}`);
  }

  registrarDecisao(reuniaoId: number, decisao: DecisaoRequest): Observable<PresencaGeral> {
    return this.http.post<PresencaGeral>(`${this.base(reuniaoId)}/decisao`, decisao);
  }

  /** "Lista de conselheiros aptos": cadastrados (Tela 1) + validados/negados nesta reunião via pop-up. */
  listarConselheirosAptos(reuniaoId: number): Observable<ConselheiroApto[]> {
    return this.http.get<ConselheiroApto[]>(`${this.base(reuniaoId)}/conselheiros-aptos`);
  }

  exportarConselheirosAptosCsv(reuniaoId: number): Observable<Blob> {
    return this.http.get(`${this.base(reuniaoId)}/conselheiros-aptos/exportar`, { responseType: 'blob' });
  }
}
