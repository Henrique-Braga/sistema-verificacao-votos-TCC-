import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from '../api-base';
import {
  DecisaoRequest,
  ImportarVotosResponse,
  LinhaVotacao,
  ResumoOpcao,
  VotoChat,
  VotoManualRequest,
  VotoResultado,
} from '../models/models';

/**
 * Tela 2 (Processar Votos e Presenças), aba "Apuração de Votação" — o coração do sistema.
 * Espelha CruzamentoController (rotas aninhadas em /api/pautas/{pautaId}/votos).
 */
@Injectable({ providedIn: 'root' })
export class CruzamentoService {
  private http = inject(HttpClient);

  private base(pautaId: number): string {
    return `${API_BASE}/pautas/${pautaId}/votos`;
  }

  importar(pautaId: number, arquivo: File): Observable<ImportarVotosResponse> {
    const formData = new FormData();
    formData.append('arquivo', arquivo);
    return this.http.post<ImportarVotosResponse>(`${this.base(pautaId)}/importar`, formData);
  }

  listar(pautaId: number): Observable<VotoResultado[]> {
    return this.http.get<VotoResultado[]>(this.base(pautaId));
  }

  registrarDecisao(pautaId: number, decisao: DecisaoRequest): Observable<VotoResultado[]> {
    return this.http.post<VotoResultado[]>(`${this.base(pautaId)}/decisao`, decisao);
  }

  registrarVotoManual(pautaId: number, voto: VotoManualRequest): Observable<VotoResultado[]> {
    return this.http.post<VotoResultado[]>(`${this.base(pautaId)}/manual`, voto);
  }

  listarChat(pautaId: number): Observable<VotoChat[]> {
    return this.http.get<VotoChat[]>(`${this.base(pautaId)}/chat`);
  }

  salvarChat(pautaId: number, itens: VotoChat[]): Observable<VotoChat[]> {
    return this.http.put<VotoChat[]>(`${this.base(pautaId)}/chat`, itens);
  }

  resumo(pautaId: number): Observable<ResumoOpcao[]> {
    return this.http.get<ResumoOpcao[]>(`${this.base(pautaId)}/resumo`);
  }

  exportarValidadosCsv(pautaId: number): Observable<Blob> {
    return this.http.get(`${this.base(pautaId)}/exportar`, { responseType: 'blob' });
  }

  /** "Lista de votação": dentre os conselheiros aptos nesta pauta, o voto de cada um, ou "não votou". */
  listarVotacao(pautaId: number): Observable<LinhaVotacao[]> {
    return this.http.get<LinhaVotacao[]>(`${this.base(pautaId)}/lista-votacao`);
  }
}
