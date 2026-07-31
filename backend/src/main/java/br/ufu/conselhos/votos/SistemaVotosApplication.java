package br.ufu.conselhos.votos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Sistema de Verificacao de Votos - Secretaria de Conselhos UFU.
 *
 * TCC (Trabalho de Conclusao de Curso) - Ciencia da Computacao.
 *
 * O sistema cruza a lista de votantes cadastrados (nome + e-mail institucional)
 * com os votos exportados do Microsoft Teams a cada pauta de uma reuniao de
 * conselho, sinalizando para a secretaria qualquer e-mail que nao conste na
 * lista de votantes, sem nunca impedir o registro do voto em si (apenas filtra
 * e apoia a decisao humana).
 */
@SpringBootApplication
public class SistemaVotosApplication {

    public static void main(String[] args) {
        SpringApplication.run(SistemaVotosApplication.class, args);
    }
}
