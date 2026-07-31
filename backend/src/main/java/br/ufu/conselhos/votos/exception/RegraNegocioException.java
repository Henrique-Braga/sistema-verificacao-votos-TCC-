package br.ufu.conselhos.votos.exception;

/**
 * Excecao lancada quando alguma regra de negocio do sistema e' violada
 * (ex.: planilha em formato invalido, e-mail duplicado, pauta ja com
 * cruzamento em andamento, etc.). Traduzida pelo GlobalExceptionHandler em
 * uma resposta HTTP 400 com mensagem legivel para o front-end.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
