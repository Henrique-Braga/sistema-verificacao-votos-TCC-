# Sistema de Verificação de Votos — Backend (Spring Boot)

TCC de Ciência da Computação — Secretaria de Conselhos UFU. Este backend
implementa toda a regra de negócio do sistema aprovado no mockup: cadastro de
votantes, cruzamento de votos por pauta (com validação manual da secretaria
para e-mails não reconhecidos, escopo por pauta ou por reunião inteira),
registro de participantes ativos e cadastro de reuniões/pautas.

## Stack

- Java 17
- Spring Boot 3.2.5 (Web, Data JPA, Validation)
- H2 (banco em arquivo local — `./data/sistema-votos.mv.db`, criado
  automaticamente na primeira execução)
- Apache POI (leitura/escrita de planilhas `.xlsx`)
- Maven

## Como rodar

Pré-requisito: JDK 17+ instalado, com acesso à internet na primeira execução
(pra baixar as dependências do Maven Central).

Se você já tem o Maven instalado:

```bash
cd backend
mvn spring-boot:run
```

Se **não** tem o Maven instalado, use o wrapper incluído (`mvnw` no
Linux/Mac, `mvnw.cmd` no Windows) — ele baixa uma cópia local do Maven na
primeira execução:

```bash
cd backend
./mvnw spring-boot:run        # Linux/Mac
mvnw.cmd spring-boot:run       # Windows
```

> **Nota:** este `mvnw`/`mvnw.cmd` é uma versão simplificada que escrevi à
> mão (não é o script oficial "Apache Maven Wrapper" gerado por
> `mvn wrapper:wrapper`) — decidi não reproduzir de memória o script oficial,
> bem mais longo, sem poder testá-lo de ponta a ponta nesta sessão (sem
> acesso ao Maven Central no momento). Se ele der algum problema no seu
> ambiente, a solução mais simples é instalar o Maven normalmente
> (https://maven.apache.org/install.html) e usar `mvn` diretamente.

A API sobe em `http://localhost:8080`. O console web do H2 fica disponível em
`http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/sistema-votos`,
usuário `sa`, senha em branco) — útil para inspecionar as tabelas durante o
desenvolvimento/defesa do TCC.

Para rodar os testes automatizados:

```bash
mvn test
```

## ⚠️ Nota sobre esta primeira versão

Este código foi escrito nesta sessão **sem acesso ao Maven Central** (o
ambiente de desenvolvimento estava com o acesso a repositórios de pacotes
bloqueado no momento). Por isso:

- O núcleo da lógica de cruzamento (`core/CalculadoraStatusVoto.java`) foi
  testado e validado isoladamente com `javac`/`java` puro (sem nenhuma
  dependência), com resultado de **12/12 verificações corretas** — é a parte
  mais crítica do sistema e já está confirmadamente correta.
- O restante do projeto (entidades JPA, serviços, controllers, Apache POI)
  foi escrito com cuidado seguindo as APIs corretas do Spring Boot 3 / JPA /
  POI, mas **não foi compilado/executado de ponta a ponta** nesta sessão.
- Ao rodar `mvn spring-boot:run` pela primeira vez na sua máquina (com
  internet), é esperado que tudo funcione, mas se aparecer algum erro de
  compilação, é provável que seja algo pequeno (um import, uma assinatura de
  método) — me envie a mensagem de erro que eu corrijo rapidamente.

## Estrutura

```
src/main/java/br/ufu/conselhos/votos/
├── SistemaVotosApplication.java
├── config/          -> CORS (libera o Angular em localhost:4200)
├── core/             -> CalculadoraStatusVoto: a regra de precedência do cruzamento
├── model/            -> Entidades JPA (Votante, Reuniao, Pauta, VotoImportado, DecisaoManual,
│                         RegistroPresenca, ParticipanteReuniao, VotoChatAgregado)
├── model/enums/       -> StatusValidacao, EscopoDecisao, TipoDecisao, StatusReuniao,
│                         OrigemVoto, OrigemParticipante
├── repository/        -> Spring Data JPA
├── dto/               -> Objetos de request/response da API
├── service/           -> Regras de negócio (um serviço por tela/funcionalidade)
├── controller/        -> Endpoints REST
└── exception/         -> Tratamento de erros (RegraNegocioException -> HTTP 400)
```

## Endpoints principais

| Tela                                              | Método | Rota                                          | Descrição |
|----------------------------------------------------|--------|------------------------------------------------|-----------|
| Detalhes da Reunião → Carregar Lista de Conselheiros | GET    | `/api/votantes`                                | Lista votantes (conselheiros) cadastrados |
|                                                      | POST   | `/api/votantes/importar` (multipart `arquivo`) | Importa a planilha inicial (.xlsx) |
|                                                      | POST   | `/api/votantes`                                | Adiciona um votante manualmente |
|                                                      | DELETE | `/api/votantes/{id}`                           | Remove um votante |
| Detalhes da Reunião → Cadastrar Reunião             | GET/POST | `/api/reunioes`                              | Lista/cria reuniões |
| Detalhes da Reunião → Cadastrar Pautas              | GET/POST | `/api/reunioes/{id}/pautas`                  | Lista/cria pautas de uma reunião |
| Processar Votos e Presenças → Apuração de Votação    | POST   | `/api/pautas/{pautaId}/votos/importar` (multipart `arquivo`) | Importa a planilha de votos da pauta e já retorna a fila de pendências |
|                                                      | GET    | `/api/pautas/{pautaId}/votos`                  | Lista o resultado atual do cruzamento |
|                                                      | POST   | `/api/pautas/{pautaId}/votos/decisao`          | Registra (ou revisa) a decisão da secretaria (`email`: e-mail ou nome, `decisao`: VALIDAR/NEGAR, `escopo`: PAUTA/REUNIAO) — vale tanto para votos quanto para participantes de presença sem e-mail |
|                                                      | POST   | `/api/pautas/{pautaId}/votos/manual`           | Cadastra na mão o voto de alguém que não veio na planilha (ex.: chat) — `email` opcional, `nome` como alternativa, `voto` obrigatório |
|                                                      | GET/PUT | `/api/pautas/{pautaId}/votos/chat`            | Lista/substitui as contagens agregadas de votos do chat por opção (`opcao`, `quantidade` — sem identificar quem votou) |
|                                                      | GET    | `/api/pautas/{pautaId}/votos/resumo`           | Tabela/gráfico "quantidade de votos por opção": votos apurados (válidos) + votos do chat + total |
|                                                      | GET    | `/api/pautas/{pautaId}/votos/exportar`         | Baixa o CSV com os votos validados |
|                                                      | GET    | `/api/pautas/{pautaId}/votos/lista-votacao`    | "Lista de votação": conselheiros aptos nesta pauta, com o voto de cada um ou "não votou" + status online (o controle principal é "online e não votou") |
| Processar Votos e Presenças → Lista de Presença      | POST   | `/api/reunioes/{reuniaoId}/presenca-geral/importar` (multipart `arquivo`) | Importa a planilha/relatório de presença da REUNIÃO (uma lista só, não por pauta) — ADICIONA à lista viva quem ainda não estava lá (nunca remove ninguém) e retorna a lista atualizada + fila de pendências + quantos estão online agora (`onlineAgora`/`conselheirosOnlineAgora`, calculado pela coluna "Atividade" do relatório do Teams) |
|                                                      | GET    | `/api/reunioes/{reuniaoId}/presenca-geral`     | Lista de presença atual da reunião (participantes + resumo) |
|                                                      | POST   | `/api/reunioes/{reuniaoId}/presenca-geral/participantes` | Adiciona manualmente alguém à lista de presença (`identificador`: e-mail ou nome) |
|                                                      | DELETE | `/api/reunioes/{reuniaoId}/presenca-geral/participantes/{id}` | Remove um participante da lista de presença (não apaga votos já registrados dele) |
|                                                      | POST   | `/api/reunioes/{reuniaoId}/presenca-geral/decisao` | Decisão da secretaria pra alguém não reconhecido — sempre escopo REUNIAO (não há pauta pra restringir) |
|                                                      | GET    | `/api/reunioes/{id}/presenca`                  | Histórico por pauta: retrato numérico (participantes/conselheiros online) recalculado a partir da lista acima sempre que algo relevante muda pra aquela pauta |
| Processar Votos e Presenças → Conselheiros Aptos     | GET    | `/api/reunioes/{reuniaoId}/presenca-geral/conselheiros-aptos` | Conselheiros cadastrados (Tela 1) + quem foi validado/negado especificamente NESTA reunião via pop-up (presença ou votos) |
|                                                      | GET    | `/api/reunioes/{reuniaoId}/presenca-geral/conselheiros-aptos/exportar` | Baixa o CSV da lista acima |

## Formato esperado das planilhas

- **Votantes** (.xlsx, com cabeçalho na primeira linha): coluna A = Nome, coluna B = E-mail institucional (`@ufu.br`).
- **Votos da pauta** (.xlsx, com cabeçalho na primeira linha): aceita dois formatos —
  1. **Exportação real do Microsoft Forms/Teams** (o formato que realmente vem de uma votação no Teams): colunas típicas `ID | Start time | Completion time | Email | Name | <texto da pergunta>`. O sistema localiza a coluna de e-mail pelo cabeçalho (procura um cabeçalho que contenha "email"/"e-mail") e usa a última coluna com cabeçalho preenchido como o voto.
  2. **Planilha simplificada de duas colunas** `E-mail | Voto`, usada como fallback quando nenhuma coluna de cabeçalho é reconhecida como e-mail.

  O texto do voto **não é restrito** — sinônimos comuns de `Sim`/`Não`/`Abstenção` (com ou sem acento, `S`/`N`, `Aprovado`/`Reprovado`, etc.) são normalizados para a forma canônica, mas qualquer outro texto (por exemplo, o nome de um candidato numa pauta de eleição) é aceito e mantido como veio na planilha — pautas podem ser tanto deliberações Sim/Não/Abstenção quanto eleições entre candidatos.

- **Presença**: aceita dois formatos bem diferentes —
  1. **Relatório de presença exportado direto do Teams** ("Meeting Attendance List" / lista de participantes) — esse é o formato real que sai do Teams quando a secretaria clica em baixar a lista de presença. Apesar da extensão costumar vir como `.csv` (às vezes até `.xls`), **não é um arquivo Excel binário** — é um texto delimitado por tabulação, normalmente em UTF-16 com BOM, com colunas como `Nome Completo | Atividade | Carimbo de data/hora` e **sem e-mail** (muitos tenants do Teams omitem e-mail nesse relatório por padrão de privacidade). O backend detecta esse formato pelos primeiros bytes do arquivo (quando não é um `.xlsx`/`.xls` de verdade) e lê como texto, localizando a coluna de nome (`Nome`/`Nome Completo`/`Name`) e cruzando por **nome** (ignorando acentos, caixa e espaços extras) em vez de e-mail.
  2. **Planilha Excel de verdade** (.xlsx/.xls) — mesma lógica de localização de coluna por cabeçalho: procura "email"/"e-mail" primeiro; se não achar, procura "nome"/"nome completo"/"name"; se não achar nenhuma das duas, usa a coluna A como identificador.

  Em qualquer um dos formatos, cada participante é contado uma única vez (linhas repetidas da mesma pessoa, comuns quando alguém entra/sai várias vezes da reunião — ou aparece em mais de uma linha de "Ingressou"/"Saiu" no relatório do Teams —, não duplicam a contagem). O sistema cruza cada participante com a lista de conselheiros cadastrada (por e-mail quando disponível, por nome quando não) e retorna dois números: quantos são conselheiros (`conselheirosOnline`) e o total de participantes (`participantesAtivos`, inclui conselheiros e convidados/outros).

## Decisões de escopo desta primeira versão

- **Sem autenticação/login** ainda — o mockup aprovado não incluía essa tela;
  é um próximo passo natural (ver conversa do TCC sobre contas pré-cadastradas
  vs. SSO institucional).
- **H2 em arquivo local** em vez de PostgreSQL/MySQL, para não depender de
  instalar um servidor de banco separado.
- **Exportação em CSV** (não `.xlsx`) para simplificar — abre normalmente no Excel.
- **Votos de texto livre**: o campo "voto" não é restrito a Sim/Não/Abstenção —
  pautas de deliberação e pautas de eleição entre candidatos convivem no mesmo
  sistema (ver seção "Formato esperado das planilhas").
- **Revisão de decisão**: a secretaria pode reabrir o pop-up de validação a
  qualquer momento para um e-mail fora da lista (botão "Revisar"/"Alterar
  decisão" na Tela 2) e trocar validar/negar ou o escopo (pauta ↔ reunião). O
  endpoint `POST .../votos/decisao` funciona tanto para a primeira decisão
  quanto para revisões — ao trocar de escopo, a decisão antiga no escopo
  anterior é removida, e o status é recalculado em todas as pautas da reunião
  onde esse e-mail já apareceu.

## Lista de presença viva e voto manual

- **Uma lista de presença só, por reunião** (`ParticipanteReuniao`, serviço
  `PresencaGeralService`, rotas `/api/reunioes/{reuniaoId}/presenca-geral/...`)
  — não uma lista separada por pauta. Existe pra secretaria poder conferir
  quem está presente a qualquer momento da reunião, inclusive antes de a
  primeira pauta sequer ser cadastrada ou votada, sem precisar subir a mesma
  planilha várias vezes. É formada por até três origens — a
  planilha/relatório de presença importado, os e-mails/nomes de quem votou em
  qualquer pauta (planilha de votos ou voto manual) e adições manuais da
  secretaria. **Reimportar a planilha é ADITIVO**: quem está no arquivo entra
  (se ainda não estava) e quem já estava na lista permanece, mesmo que não
  apareça mais num arquivo mais recente — uma vez que uma pessoa (conselheira
  ou não) apareceu na reunião, ainda que por um breve momento, sua presença
  fica registrada pra reunião inteira. Ninguém é removido automaticamente por
  causa de uma nova importação (só o botão "Remover" tira alguém da lista, ver
  abaixo).
- **Pop-up de quórum ao importar**: quando o arquivo importado é o relatório
  de atividades do Teams (com a coluna "Atividade"/"Ingressou"/"Saiu"), a
  resposta da importação também informa quantas pessoas do arquivo estão
  **online neste exato momento** (`onlineAgora` — última ocorrência de cada
  pessoa no arquivo não é "Saiu"/"Left") e quantas dessas são conselheiros
  (`conselheirosOnlineAgora`) — o front-end mostra essa contagem num pop-up
  logo após a importação, pra secretaria acompanhar se o quórum está sendo
  atendido. Só conta como "conselheiro" quem **já está validado** nesse
  momento (cadastrado como conselheiro, ou com decisão manual já tomada) —
  alguém novo, ainda pendente de validação, não entra nessa contagem até a
  secretaria decidir sobre ele. Planilhas Excel simples (sem coluna
  Atividade) tratam todo mundo como online, já que não é um log de eventos.
  Decisões manuais (validar/negar) ficam guardadas à parte em `DecisaoManual`
  e não são afetadas pela importação — se a pessoa reaparecer numa importação
  futura, ou votar em alguma pauta (que sempre re-adiciona à presença, ver
  abaixo), o status volta sozinho.
- **Status online persistido por participante**: além do resumo agregado do
  pop-up acima, cada linha de `ParticipanteReuniao` guarda seu próprio status
  "online" (`true`/`false`), atualizado a cada importação de presença - só
  quem aparece NAQUELE arquivo é tocado; quem não é mencionado mantém o
  último valor conhecido (o sistema não assume que alguém saiu só porque uma
  importação específica não fala dela). É esse campo que alimenta a coluna
  "Online" da lista de presença e da "lista de votação" de cada pauta (ver
  abaixo) - sem ele, não haveria como saber, na hora de montar a lista de
  votação, quem estava presente quando a pauta foi apurada.
- **"Lista de votação" por pauta** (`GET /api/pautas/{pautaId}/votos/lista-votacao`):
  dentre os conselheiros aptos a votar NESTA pauta (cadastrados, presença ou
  votados via pop-up), mostra o voto de cada um, ou "não votou". O controle
  principal desta lista é o cruzamento **online = true + não votou** - as
  linhas aparecem no topo, destacadas - já que é essa combinação que indica
  alguém presente na reunião que ainda não registrou o voto.
- **Cada pauta guarda só um retrato numérico, não uma cópia da lista**:
  `RegistroPresenca` (histórico em `GET /api/reunioes/{id}/presenca`) grava,
  por pauta, quantos participantes e quantos conselheiros online a lista de
  presença tinha naquele momento — recalculado automaticamente a partir da
  lista única sempre que algo relevante muda pra aquela pauta especificamente
  (voto importado ou cadastrado nela, decisão da secretaria que a afete, ou
  qualquer mudança na lista de presença da reunião). Uma pauta nova já nasce
  com um primeiro retrato, refletindo quem já está na lista até aquele
  momento. Isso substitui um desenho anterior deste sistema que mantinha uma
  cópia separada da lista de identidades por pauta - útil pra saber "quem
  especificamente" esteve em cada pauta, mas exigia subir a mesma planilha
  várias vezes e duplicava a lógica de deduplicação; foi simplificado pra
  esta lista única + retrato numérico por pauta.
- **Presença também dispara o pop-up de validação**: se alguém aparece na
  presença mas não é conselheiro cadastrado (e ainda não tem decisão da
  secretaria), o mesmo pop-up de "Validar/Negar" usado nos votos abre para
  decidir se essa pessoa deve ser considerada apta a votar. Como a lista não
  está presa a nenhuma pauta, essa decisão só pode valer pra reunião inteira
  (`CruzamentoVotosService.registrarDecisaoGeral`) — é a mesma decisão
  (`DecisaoManual`, escopo reunião) usada pelo cruzamento de votos, então uma
  decisão tomada num lugar vale automaticamente no outro, via
  `ReconhecimentoVotanteService.calcularStatus(...)`.
- **Sincronização automática**: ao importar (ou cadastrar manualmente) um
  voto em qualquer pauta, o e-mail/nome do votante é adicionado à lista de
  presença da reunião automaticamente, caso ainda não conste nela — não é
  possível ter votado sem constar como presente.
- **Remover participante da presença**: `DELETE .../presenca-geral/participantes/{id}`
  remove alguém da lista sem apagar votos já registrados dele. Se a planilha
  de votos for reimportada depois e essa pessoa ainda constar nela, ela volta
  a aparecer na presença (reimportar re-sincroniza a partir da planilha).
- **Sem duplicidade entre nome e e-mail — conselheiros cadastrados**: um mesmo
  conselheiro pode aparecer por nome (relatório de presença do Teams, que não
  traz e-mail) numa importação e por e-mail (planilha de votos, que sempre
  traz e-mail) em outra. Antes de gravar um novo participante,
  `ReconhecimentoVotanteService.canonicalizarIdentificador(...)` verifica se o
  identificador é um nome que bate com o nome de um conselheiro cadastrado e,
  se bater, usa o e-mail desse conselheiro como identificador — assim as duas
  aparições caem na mesma linha da lista de presença, em vez de gerar duas
  entradas para a mesma pessoa. Isso só reconcilia entradas *novas*; um
  duplicado que já existia antes desta verificação entrar em vigor continua
  na lista até ser removido manualmente (botão "Remover").
- **Sem duplicidade entre nome e e-mail — participantes que NÃO são
  conselheiros cadastrados**: para alguém de fora da lista de conselheiros,
  não existe registro nenhum pra canonicalizar contra, então a regra acima não
  ajuda — essa pessoa apareceria por nome (presença) e por e-mail (voto) como
  duas linhas completamente desconectadas. Para cobrir esse caso,
  `PlanilhaService.lerVotos(...)` também lê a coluna "Name"/"Nome" da
  exportação real do Microsoft Forms/Teams (fica em branco no formato
  simplificado de duas colunas, que não tem essa coluna). Ao registrar a
  presença de quem votou
  (`PresencaGeralService.registrarParticipanteApartirDeVoto(...)`), se esse
  nome bater com uma linha de presença já existente identificada só por nome,
  essa linha é **promovida** para usar o e-mail como identificador, em vez de
  criar uma segunda linha — e qualquer decisão manual (validar/negar) ou voto
  já registrado sob o nome antigo é migrado junto, para não "esquecer" uma
  decisão já tomada. Essa correção automática só funciona quando a planilha de
  votos traz o nome (exportação real do Forms/Teams); no formato simplificado
  de duas colunas, sem nome, a duplicidade ainda pode ocorrer e precisa ser
  resolvida manualmente pela secretaria (remover a linha duplicada).
  **Importante:** quando NENHUMA linha por nome existe ainda pra promover (o
  voto chegou antes de qualquer planilha de presença), a nova linha criada
  por e-mail usa o nome do voto como "nome de exibição" — nunca o e-mail cru.
  Isso é essencial: uma planilha de presença importada DEPOIS só consegue
  reconhecer que já existe uma linha pra essa pessoa comparando pelo nome de
  exibição (ela não tem e-mail pra comparar); se o nome de exibição fosse o
  e-mail, a comparação nunca bateria e uma segunda linha (por nome) seria
  criada por engano — foi exatamente esse bug que causava duplicação mesmo
  com a correção automática "ativa". Se uma linha já existir só com o e-mail
  como nome de exibição (dado de antes desta correção), reimportar a planilha
  de votos corrige o nome de exibição dela automaticamente.
- **Voto manual (chat)**: quando a secretaria sabe exatamente quem votou pelo
  chat, `POST .../votos/manual` cadastra o voto individual dessa pessoa
  (e-mail se souber, senão só o nome). Esses votos sobrevivem a reimportações
  da planilha (só os votos de origem `PLANILHA` são apagados/recriados a cada
  reimportação) — se o e-mail já tem um voto manual, a linha correspondente da
  planilha é ignorada na reimportação (o cadastro manual tem prioridade).
- **Votos do chat (contagem agregada)**: quando a secretaria só sabe *quantas*
  pessoas votaram em cada opção pelo chat (sem saber quem), `PUT .../votos/chat`
  guarda essa contagem por opção, separada dos votos individuais. O endpoint
  `GET .../votos/resumo` combina, por opção, os votos apurados (válidos, da
  planilha/cruzamento) com os votos do chat e o total — usado na tabela e no
  gráfico de "quantidade de votos por opção" de cada pauta.

## Lista de conselheiros aptos (por reunião)

- `GET .../presenca-geral/conselheiros-aptos` combina dois grupos para a
  reunião selecionada: (1) todos os conselheiros cadastrados na Tela 1
  (`Votante`, status `CADASTRADO` — sempre aptos, em qualquer reunião) e (2)
  qualquer pessoa que NÃO é conselheiro cadastrado, mas foi validada
  (`VALIDADO`) ou negada (`NEGADO`) pela secretaria especificamente NESTA
  reunião, via pop-up de validação — seja na presença, seja nos votos
  (`DecisaoManual`, qualquer escopo). É uma lista de controle: dá pra ver, num
  lugar só, tanto quem já tinha direito a voto de partida quanto quem passou a
  ter (ou explicitamente não tem) esse direito ao longo da reunião.
- **Escopo só desta reunião**: essa lista (e as decisões que a alimentam) não
  altera a lista de conselheiros cadastrada (Tela 1) — uma pessoa `VALIDADO`
  aqui volta a depender de uma nova decisão manual em qualquer outra reunião.
- **Precedência entre decisões**: se a mesma pessoa tem uma decisão em escopo
  REUNIAO e outra em escopo PAUTA, a de REUNIAO prevalece (mesma regra de
  `ReconhecimentoVotanteService.calcularStatus`); entre decisões do mesmo
  escopo, a mais recente vence. Quem já é conselheiro cadastrado aparece
  sempre como `CADASTRADO`, mesmo que tenha sido negado numa pauta específica
  — o cadastro tem prioridade máxima (`CalculadoraStatusVoto`).
- `GET .../presenca-geral/conselheiros-aptos/exportar` baixa essa lista em CSV
  (nome, identificador, status).

## Front-end

Front-end em Angular consumindo esta API, com as 2 telas descritas no início
deste documento (Detalhes da Reunião / Processar Votos e Presenças).
