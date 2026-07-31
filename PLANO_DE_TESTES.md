# Plano de testes — mudanças desta sessão

Roteiro manual para validar, na sua máquina (com o backend rodando de verdade), tudo que foi
alterado nesta sessão. Sugiro seguir na ordem — os blocos C a G dependem de dados criados no
bloco A. Se possível, comece com o banco H2 local zerado (apague `backend/data/` antes) pra não
misturar com dados antigos que já tinham as duplicações relatadas.

## A. Preparação

1. Cadastre uma reunião (Detalhes da Reunião → Cadastrar Reunião).
2. Cadastre 2 pautas nessa reunião.
3. Em "Carregar Lista de Conselheiros", **selecione a reunião que você acabou de criar** no
   seletor no topo da aba, depois cadastre alguns conselheiros manualmente (ou importe uma
   planilha) — inclua pelo menos um nome que você vai reusar em testes de e-mail depois (ex.:
   "Fulano de Tal" / fulano@ufu.br).

**Verificar:** os conselheiros cadastrados aparecem na lista, sem duplicar.

## B. Lista de conselheiros pertence à reunião (mudança desta sessão)

Antes, a lista de conselheiros era global — cadastrada uma vez, valia (e podia ser apagada) em
qualquer reunião. Isso causava um problema real: remover alguém pensando "não faz parte desta
reunião" apagava a pessoa de **todas** as reuniões, passadas e futuras. Agora cada reunião tem a
sua própria lista, independente das demais — como já acontecia com as pautas.

1. Cadastre uma **segunda reunião** (pode ser de outro conselho, ex. CONGRAD).
2. Vá em "Carregar Lista de Conselheiros" e selecione essa segunda reunião no seletor do topo.

**Verificar:**
- A lista aparece **vazia** — ninguém da primeira reunião (passo A.3) aparece aqui. Isso é
  esperado: é o comportamento novo, não um bug.
3. Cadastre um conselheiro (ex. "Beltrano" / beltrano@ufu.br) nesta segunda reunião.
4. Volte no seletor para a **primeira** reunião (a do passo A).

**Verificar:**
- "Beltrano" **não aparece** na lista da primeira reunião — cada lista é isolada.
- O(s) conselheiro(s) cadastrados no passo A.3 continuam lá, intactos.
5. Na primeira reunião, remova um dos conselheiros cadastrados no passo A.3 (botão "Remover").
6. Volte para a segunda reunião.

**Verificar:** "Beltrano" continua lá — remover na primeira reunião não afetou a segunda (esse é
exatamente o bug que motivou essa mudança).
7. Tente cadastrar, na mesma reunião, dois conselheiros com o mesmo e-mail.

**Verificar:** o sistema recusa ("Ja existe um votante cadastrado com este e-mail nesta
reuniao") — a trava de e-mail único continua funcionando, só que agora por reunião (o mesmo
e-mail pode existir em reuniões diferentes, ex. alguém que participa de mais de um conselho).

## C. Conselheiros aptos por reunião (relocado para Detalhes da Reunião)

1. Vá em Detalhes da Reunião → Carregar Lista de Conselheiros e role até o card "Conselheiros
   aptos por reunião".
2. Selecione a reunião criada no passo A.

**Verificar:**
- A tabela mostra os conselheiros cadastrados como "Cadastrado" (badge verde).
- O botão "Baixar lista de conselheiros aptos (.csv)" funciona e o CSV reflete a tabela.
- **Não existe mais** nenhuma aba/seção "Conselheiros Aptos" dentro de Processar Votos e
  Presenças — só restaram "Apuração de Votação" e "Lista de Presença".

## D. Presença — importação aditiva, ordem dos pop-ups, status online

1. Em Processar Votos e Presenças → Lista de Presença, importe uma planilha/relatório de presença
   do Teams (com coluna Atividade) contendo **pelo menos uma pessoa que ainda não é conselheiro
   cadastrado**.
2. Observe a ordem dos pop-ups.

**Verificar:**
- O pop-up de **validação** (perguntando se a pessoa nova é conselheiro) aparece **antes** do
  pop-up de **quórum**. O quórum só aparece depois que você validar/negar todo mundo pendente
  dessa importação.
- Os números do pop-up de quórum ("Pessoa(s) online agora" e "Conselheiro(s) online agora") batem
  exatamente com o que a tabela de presença mostra logo depois de fechar o pop-up — conte
  manualmente as linhas "Online" + "Apto a votar" na tabela e compare com o segundo número do
  pop-up. (Esse era o bug relatado: pop-up mostrando menos gente apta do que a tabela.)
3. Importe uma **segunda planilha de presença**, com um subconjunto diferente de pessoas (algumas
   repetidas, uma pessoa nova).

**Verificar:**
- Ninguém da primeira importação sumiu (a lista é só por adição).
- Quem não aparece na segunda planilha mantém o último status Online/Offline conhecido (não vira
  Offline automaticamente só por não constar no arquivo novo).
- Quem aparece nas duas mantém uma única linha (sem duplicar).

## E. Anti-duplicação por nome vs. e-mail (o bug original relatado)

Este é o teste mais importante — reproduz exatamente os casos que você reportou (Silvano, Amanda,
Arthur, Davi, Mauricio).

1. Importe uma planilha de **presença** (Teams, só nomes) contendo uma pessoa que **não** é
   conselheiro cadastrado, ex. "FULANO DE TAL TESTE".
2. Confira que ela aparece na Lista de Presença como uma linha só, por nome.
3. Agora, na Apuração de Votação, carregue (ou cadastre manualmente) um voto de
   "fulano.teste@ufu.br" com o nome "Fulano de Tal Teste" preenchido.

**Verificar:**
- A pessoa **não duplica** — a linha que era por nome passa a ser identificada pelo e-mail, mas
  continua sendo uma linha só na Lista de Presença.
- Se essa pessoa já tinha sido validada/negada pela secretaria enquanto só constava por nome, a
  decisão é preservada depois da promoção para e-mail.
4. Repita o inverso: cadastre primeiro um voto por e-mail (sem presença ainda), depois importe uma
   planilha de presença que traga essa mesma pessoa só pelo nome.

**Verificar:** também não duplica (o nome-only da presença deve casar com a linha já existente por
e-mail, via nome de exibição).

## F. Voto manual não pede validação extra

1. Na Apuração de Votação, use "Cadastrar voto individual na mão" para registrar o voto de alguém
   que **não** é conselheiro cadastrado (nome + voto, e-mail opcional).

**Verificar:**
- O voto é salvo e a pessoa aparece em "Resultado do cruzamento" já como **Válido**, sem abrir o
  pop-up de validação depois.
- Ela também aparece na Lista de Presença como "Apto a votar", **online** (ver item G abaixo).
2. Repita cadastrando o voto manual de alguém que **já é** conselheiro cadastrado.

**Verificar:** nada quebra — continua válido normalmente (esse caminho não deveria criar decisão
manual nenhuma, já que a pessoa já é reconhecida).

## G. Marcar como online quando vota (o bug do Silvano)

1. Importe uma planilha de presença em que uma pessoa apareça como **Offline** (ou não apareça
   numa importação mais recente, mantendo o Offline anterior).
2. Cadastre (planilha ou manual) um voto dessa mesma pessoa.

**Verificar:** depois do voto, essa pessoa passa a aparecer como **Online** na Lista de Presença —
mesmo sem uma nova planilha de presença ter sido importada.

## H. Lista de votação (por pauta)

1. Selecione uma pauta com votos e presença já carregados.
2. Confira a tabela "Lista de votação".

**Verificar:**
- Só aparecem conselheiros **online agora** — ninguém offline ou nunca visto numa planilha com
  coluna Atividade deve aparecer aqui.
- Quem está online e ainda não votou fica destacado em amarelo, sempre no topo.
- As setinhas ▲/▼ em cada cabeçalho (Nome/e-mail, Presença, Voto) reordenam a tabela
  corretamente nos dois sentidos.
- O contador acima da tabela ("X online sem votar · Y online e votaram") bate com as linhas
  visíveis.

## I. Cartões de resumo — consistência dos números

1. Na Apuração de Votação, depois de carregar votos de uma pauta, confira os 4 cartões abaixo do
   gráfico ("Total de votos válidos", "Conselheiros que votaram", "Votos negados", "Online sem
   votar") contra a tabela "Resultado do cruzamento" e a "Lista de votação" — os números devem
   bater exatamente (conte manualmente pra conferir).
2. Na Lista de Presença, confira o cartão "Conselheiros online agora (direito a voto)" no topo
   contra a contagem manual de linhas "Online" + "Apto a votar" na tabela logo abaixo.
3. Confira os cartões do card "Histórico de presença por pauta" (Pautas com presença registrada,
   Participantes ativos na última pauta, Média de conselheiros aptos por pauta, Média de
   participantes ativos por pauta) contra a tabela de histórico por pauta, linha a linha.

**Verificar:** nenhum desses números diverge do que as tabelas mostram — esse foi o padrão de bug
mais recorrente nesta sessão (números calculados em dois lugares diferentes saindo diferentes).

## J. Casos de borda / regressão

- Remover uma pessoa da Lista de Presença e baixar o CSV — o CSV não deve incluir quem foi
  removido.
- Alterar uma decisão (validar → negar, ou vice-versa) pela Lista de Presença e conferir que isso
  também atualiza a Apuração de Votação da pauta atual (e o histórico).
- Testar o caso "Mauricio Escarpinati" (cadastrado) vs. "MAURICIO CUNHA ESCARPINATI" (Teams): isso
  **deve continuar aparecendo como duas entradas diferentes** — não é bug, é o sistema recusando
  fundir identidades por segurança. Confirme que ainda dá pra resolver manualmente pelo pop-up.
- Trocar de pauta e de reunião várias vezes seguidas, conferindo que os cartões/listas sempre
  recarregam para os dados certos (sem "vazar" dado da pauta/reunião anterior).

## K. Front-end — checagem de tipos

Já rodei localmente um `tsc --noEmit` isolado sobre todo o `frontend/src/app` depois de cada
mudança e não há erro de tipo pendente. Isso cobre erros de compilação, mas **não substitui** os
testes manuais acima, que dependem do backend rodando de verdade (o sandbox aqui não consegue
buildar/rodar o Spring Boot por causa do bloqueio de rede pro Maven Central).
