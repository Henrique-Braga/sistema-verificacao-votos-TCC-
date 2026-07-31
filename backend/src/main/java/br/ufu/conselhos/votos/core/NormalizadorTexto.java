package br.ufu.conselhos.votos.core;

import java.text.Normalizer;

/**
 * Normalizacao de texto reutilizada em mais de um lugar do sistema: comparar
 * nomes de participantes (planilha de presenca do Teams x lista de
 * conselheiros cadastrada) ignorando acentos, caixa e espacos extras/duplos.
 *
 * Isolado numa classe utilitaria porque a mesma regra precisa valer tanto na
 * leitura da planilha ({@link br.ufu.conselhos.votos.service.PlanilhaService})
 * quanto na verificacao de reconhecimento
 * ({@link br.ufu.conselhos.votos.service.ReconhecimentoVotanteService}) - se
 * cada lado normalizasse "do seu jeito", nomes que deveriam bater poderiam
 * silenciosamente deixar de casar.
 */
public final class NormalizadorTexto {

    private NormalizadorTexto() {
    }

    /**
     * Remove acentos, colapsa espacos internos repetidos e converte para
     * maiusculas. Usado para comparar nomes de pessoas (ex.: "José  da Silva "
     * e "JOSE DA SILVA" devem ser considerados o mesmo identificador).
     */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.trim().toUpperCase().replaceAll("\\s+", " ");
    }
}
