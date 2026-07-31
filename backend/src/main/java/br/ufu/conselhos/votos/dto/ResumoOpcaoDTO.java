package br.ufu.conselhos.votos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma linha da tabela/gráfico "quantidade de votos por opção" de uma pauta:
 * quantos votos válidos foram apurados pela planilha/cruzamento, quantos
 * vieram do chat (contagem agregada), e o total (soma dos dois).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResumoOpcaoDTO {

    private String opcao;
    private long votosApurados;
    private int votosChat;
    private long total;
}
