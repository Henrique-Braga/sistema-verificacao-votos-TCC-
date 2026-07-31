package br.ufu.conselhos.votos.model.enums;

/**
 * Origem de um voto importado - usada para que reimportar a planilha de
 * votos de uma pauta (que normalmente recomeça do zero) não apague votos
 * cadastrados manualmente pela secretaria (ex.: alguém que votou pelo chat).
 */
public enum OrigemVoto {
    /** Veio da planilha exportada do Teams/Forms. */
    PLANILHA,
    /** Cadastrado manualmente pela secretaria (ex.: voto enviado pelo chat). */
    MANUAL
}
