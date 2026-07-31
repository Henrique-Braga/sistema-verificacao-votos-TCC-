import { Routes } from '@angular/router';

/**
 * As 2 telas do sistema: Detalhes da Reunião (preparação) e Processar Votos
 * e Presenças (apuração), na mesma ordem/numeração da sidebar aprovada.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'detalhes-reuniao' },
  {
    path: 'detalhes-reuniao',
    loadComponent: () =>
      import('./features/detalhes-reuniao/detalhes-reuniao.component').then(
        (m) => m.DetalhesReuniaoComponent
      ),
    title: 'Detalhes da Reunião — Sistema de Verificação de Votos',
  },
  {
    path: 'processar-votos',
    loadComponent: () =>
      import('./features/processar-votos/processar-votos.component').then(
        (m) => m.ProcessarVotosComponent
      ),
    title: 'Processar Votos e Presenças — Sistema de Verificação de Votos',
  },
  { path: '**', redirectTo: 'detalhes-reuniao' },
];
