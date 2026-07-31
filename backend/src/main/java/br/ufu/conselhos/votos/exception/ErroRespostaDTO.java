package br.ufu.conselhos.votos.exception;

import java.time.LocalDateTime;

public record ErroRespostaDTO(LocalDateTime timestamp, int status, String erro, String mensagem) {

    public static ErroRespostaDTO de(int status, String erro, String mensagem) {
        return new ErroRespostaDTO(LocalDateTime.now(), status, erro, mensagem);
    }
}
