# Sistema de Verificação de Votos — Guia de Uso

Este é um guia simples para instalar e abrir o Sistema de Verificação de Votos
no computador da Secretaria de Conselhos. Ele foi escrito para quem **não**
trabalha com informática no dia a dia — não é necessário entender de
programação para seguir os passos abaixo.

O sistema roda **direto neste computador** (não precisa de internet depois de
instalado, exceto na primeira vez) e os dados ficam salvos automaticamente
aqui mesmo, dentro da pasta do sistema.

---

## Parte 1 — O que precisa ser instalado (só uma vez)

Antes de usar o sistema pela primeira vez, é preciso instalar dois programas
gratuitos no computador. Isso só precisa ser feito **uma única vez** — depois
disso, abrir o sistema no dia a dia é bem mais simples (ver Parte 2).

### 1. Java (versão 17 ou mais recente)

O Java é o que faz o "motor" do sistema funcionar.

1. Acesse: **https://adoptium.net/temurin/releases/?version=17**
2. Escolha: Operating System = **Windows**, Architecture = **x64**, Package Type = **JDK**
3. Baixe o arquivo `.msi` e dê duplo clique para instalar
4. Siga o instalador até o fim, aceitando as opções padrão
5. Feche e abra o computador novamente (reiniciar) depois de instalar

### 2. Node.js (versão 18 ou mais recente)

O Node.js é o que faz a tela do sistema funcionar.

1. Acesse: **https://nodejs.org/**
2. Baixe a versão marcada como **"LTS"** (é a recomendada, mais estável)
3. Dê duplo clique no instalador baixado e siga até o fim, aceitando as opções padrão
4. Feche e abra o computador novamente (reiniciar) depois de instalar

### 3. Preparar o sistema

Depois de instalar os dois programas acima e reiniciar o computador:

1. Abra a pasta do sistema (a pasta que tem `iniciar-sistema.bat`, e as pastas `backend` e `frontend` dentro)
2. Entre na pasta `frontend`
3. Clique na barra de endereço do Windows (lá em cima, onde mostra o caminho da pasta), apague o que está escrito, digite `cmd` e aperte Enter — isso abre uma janela preta já na pasta certa
4. Na janela preta, digite exatamente isto e aperte Enter:
   ```
   npm install
   ```
5. Aguarde terminar (pode levar alguns minutos na primeira vez — ele está baixando os componentes do sistema)

Pronto — a preparação só precisa ser feita essa vez. Depois disso, é só usar o atalho da Parte 2.

---

## Parte 2 — Como abrir o sistema no dia a dia

1. Vá até a pasta do sistema
2. Dê **duplo clique** no arquivo **`iniciar-sistema.bat`**
3. Duas janelas pretas vão abrir — **isso é normal, não feche nenhuma delas**
4. Aguarde cerca de 40 segundos — o sistema vai abrir sozinho no navegador
5. Se o navegador não abrir sozinho, acesse manualmente este endereço: **http://localhost:4200**

Pronto, o sistema está aberto e pronto para uso.

> **Importante:** enquanto estiver usando o sistema, mantenha as duas janelas
> pretas abertas (podem ficar minimizadas na barra de tarefas, sem problema —
> só não pode fechá-las). Elas são o "motor" do sistema rodando por trás da
> tela. Se fechar as janelas pretas, o sistema para de funcionar no navegador.

## Como fechar o sistema no fim do dia

Dê duplo clique no arquivo **`parar-sistema.bat`** — ele fecha tudo
automaticamente. Se preferir, também pode simplesmente fechar as duas
janelas pretas na mão (clicando no X de cada uma).

---

## Onde ficam os dados

Todas as informações cadastradas (votantes, reuniões, pautas, resultados de
votação) ficam salvas automaticamente dentro da pasta do sistema, em
`backend\data`. Não é preciso "salvar" nada manualmente — o sistema grava tudo
sozinho conforme você usa.

**Recomendação:** de vez em quando (por exemplo, uma vez por mês), copie a
pasta inteira do sistema para um pen drive ou outro local, como backup de
segurança — assim, se algo acontecer com este computador, as informações não
se perdem.

---

## Problemas comuns

**O atalho abriu as janelas pretas, mas o navegador não abriu nada / mostra erro.**
Aguarde mais um pouco (o sistema pode demorar até 1 minuto na primeira vez do
dia) e tente acessar `http://localhost:4200` de novo. Se persistir, veja se
alguma das duas janelas pretas mostra uma mensagem em vermelho — se sim, tire
um print e envie para o suporte.

**Uma das janelas pretas fechou sozinha ou mostra erro em vermelho.**
Dê duplo clique de novo no `iniciar-sistema.bat` para tentar reabrir. Se o
erro continuar, tire um print da mensagem e envie para o suporte.

**Preciso usar o sistema em outro computador.**
Os passos da Parte 1 (instalar Java e Node.js, e o `npm install`) precisam
ser refeitos nesse outro computador — os dados salvos, porém, não vão junto
automaticamente; seria preciso copiar a pasta `backend\data` do computador
antigo para o novo.

---

## Suporte

Em caso de dúvida ou problema não coberto por este guia, entre em contato com
Henrique (desenvolvedor do sistema).
