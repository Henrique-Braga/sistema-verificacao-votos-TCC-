# Sistema de Verificação de Votos — Frontend (Angular)

TCC de Ciência da Computação — Secretaria de Conselhos UFU. Interface Angular
que consome a API do backend Spring Boot e replica fielmente as 3 telas do
mockup aprovado: Votantes, Verificação de Pauta (Cruzamento de Votos +
Participantes Ativos) e Reuniões e Pautas.

## Stack

- Angular 17 (standalone components — sem NgModules)
- TypeScript 5.4, modo `strict`
- RxJS 7
- Sem bibliotecas de UI externas — os estilos são um CSS próprio
  (`src/styles.css`) portado diretamente do mockup HTML aprovado, para manter
  exatamente a mesma identidade visual (cores, botões, tabelas, badges, modal,
  toast) sem introduzir dependências extras.

## Como rodar

Pré-requisito: Node.js 18+ e npm instalados, com o **backend já rodando em
`http://localhost:8080`** (ver `../backend/README.md`).

```bash
cd frontend
npm install
npm start          # equivalente a: ng serve
```

A aplicação sobe em `http://localhost:4200` e já está configurada (CORS no
backend + `API_BASE` no frontend) para conversar com a API em
`http://localhost:8080/api`.

Para gerar um build de produção (arquivos estáticos em `dist/`):

```bash
npm run build
```

## ⚠️ Nota sobre esta primeira versão

Este código foi escrito nesta sessão **sem acesso ao registro npm** (o
ambiente de desenvolvimento estava com o acesso a repositórios de pacotes
bloqueado no momento — o mesmo bloqueio documentado no README do backend
para o Maven Central). Por isso:

- Não foi possível rodar `npm install` / `ng serve` / `ng build` de ponta a
  ponta nesta sessão para confirmar a compilação real com o Angular
  Compiler (`strictTemplates`).
- Como mitigação, todos os arquivos `.ts` foram verificados com o compilador
  TypeScript puro (`tsc --noEmit`, sem os pacotes `@angular/*` instalados)
  para garantir que não há erros de sintaxe — o resultado foi limpo (os
  únicos avisos residuais são de tipos implícitos que desaparecem assim que
  `@angular/common`/`rxjs` estiverem instalados e puderem ser resolvidos).
  Os templates HTML foram revisados manualmente e tiveram o balanceamento de
  chaves de interpolação (`{{ }}`) conferido por script.
- Todo o código foi escrito espelhando exatamente os DTOs, enums e rotas do
  backend (ver `src/app/core/models` e `src/app/core/services`), então a
  superfície de contrato entre front e back deve bater. Ainda assim, é
  esperado que possam aparecer pequenos ajustes na primeira execução real —
  qualquer erro de compilação do Angular CLI tende a ser localizado e fácil
  de corrigir (um import, um binding de template).

## Estrutura

```
src/app/
├── app.component.ts/.html/.css   -> shell: topbar + sidebar + router-outlet
├── app.config.ts                 -> providers (router, HttpClient)
├── app.routes.ts                 -> rotas das 3 telas
├── core/
│   ├── api-base.ts                -> URL base da API (http://localhost:8080/api)
│   ├── status-voto.util.ts        -> tradução de StatusValidacao em badges (Tela 2)
│   ├── models/                    -> interfaces TS espelhando os DTOs/enums do backend
│   └── services/                  -> wrappers HttpClient (um serviço por controller)
├── shared/
│   ├── toast/                     -> notificação flutuante (substitui os `alert()` do mockup)
│   └── modal-validacao/           -> pop-up de e-mail não reconhecido, com o checkbox
│                                      "aplicar para toda a reunião"
└── features/
    ├── votantes/                  -> Tela 1
    ├── verificacao-pauta/         -> Tela 2 (sub-abas Cruzamento de Votos / Participantes Ativos)
    └── reunioes/                  -> Tela 3
```

## Fluxo replicado do mockup

1. **Votantes**: upload da planilha inicial (`POST /api/votantes/importar`),
   cadastro manual, remoção e exportação client-side da lista em `.csv`.
2. **Verificação de Pauta**: ao selecionar reunião → pauta, o resultado de um
   cruzamento já existente é recarregado automaticamente (o backend persiste
   por pauta). Ao subir uma nova planilha de votos, os e-mails fora da lista
   de votantes entram numa fila e o pop-up de validação abre um de cada vez —
   exatamente como no mockup — com a opção de aplicar a decisão só para a
   pauta atual ou para todas as pautas restantes da reunião. A planilha
   validada pode ser baixada em `.csv`.
3. **Reuniões e Pautas**: cadastro de uma reunião com uma ou mais pautas em
   sequência (a reunião é criada primeiro, depois cada pauta é enviada em
   ordem), listagem das reuniões cadastradas e visualização das pautas de
   cada uma.

## Próximo passo

Empacotamento final (backend + frontend) e revisão de consistência entre as
duas partes antes da entrega (ver Tarefa "Verificação e empacotamento final").
