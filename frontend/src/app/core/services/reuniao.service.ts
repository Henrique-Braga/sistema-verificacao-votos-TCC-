import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from '../api-base';
import { Pauta, RegistroPresenca, Reuniao } from '../models/models';

/** Tela 1 (Detalhes da Reunião), abas "Cadastrar Reunião" / "Cadastrar Pautas". Espelha ReuniaoController. */
@Injectable({ providedIn: 'root' })
export class ReuniaoService {
  private http = inject(HttpClient);
  private readonly base = `${API_BASE}/reunioes`;

  listar(): Observable<Reuniao[]> {
    return this.http.get<Reuniao[]>(this.base);
  }

  buscar(id: number): Observable<Reuniao> {
    return this.http.get<Reuniao>(`${this.base}/${id}`);
  }

  criar(reuniao: Omit<Reuniao, 'id' | 'quantidadePautas'>): Observable<Reuniao> {
    return this.http.post<Reuniao>(this.base, reuniao);
  }

  listarPautas(reuniaoId: number): Observable<Pauta[]> {
    return this.http.get<Pauta[]>(`${this.base}/${reuniaoId}/pautas`);
  }

  criarPauta(reuniaoId: number, pauta: Omit<Pauta, 'id' | 'reuniaoId'>): Observable<Pauta> {
    return this.http.post<Pauta>(`${this.base}/${reuniaoId}/pautas`, pauta);
  }

  listarPresenca(reuniaoId: number): Observable<RegistroPresenca[]> {
    return this.http.get<RegistroPresenca[]>(`${this.base}/${reuniaoId}/presenca`);
  }
}
