package br.ufu.conselhos.votos.core;

import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testes unitarios do coracao do sistema (nenhuma dependencia de Spring/JPA
 * e' necessaria para rodar esta classe - "mvn test" a executa isoladamente).
 *
 * Os mesmos cenarios foram validados manualmente (via javac/java puro, sem
 * Maven) durante o desenvolvimento, em CalculadoraStatusVotoManualCheck -
 * esta classe e' a versao formal, em JUnit 5, para rodar continuamente junto
 * com o restante da suite de testes do projeto.
 */
class CalculadoraStatusVotoTest {

    @Test
    @DisplayName("E-mail reconhecido na lista de votantes -> RECONHECIDO, mesmo sem decisao manual")
    void reconhecidoSemDecisoes() {
        assertEquals(StatusValidacao.RECONHECIDO,
            CalculadoraStatusVoto.calcular(true, (TipoDecisao) null, null));
    }

    @Test
    @DisplayName("E-mail desconhecido, sem nenhuma decisao -> PENDENTE (deve disparar o pop-up)")
    void desconhecidoSemDecisao() {
        assertEquals(StatusValidacao.PENDENTE,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, null));
    }

    @Test
    @DisplayName("E-mail desconhecido, validado so para esta pauta -> VALIDADO_PAUTA")
    void validadoSoParaPauta() {
        assertEquals(StatusValidacao.VALIDADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, TipoDecisao.VALIDAR));
    }

    @Test
    @DisplayName("E-mail desconhecido, negado so para esta pauta -> NEGADO_PAUTA")
    void negadoSoParaPauta() {
        assertEquals(StatusValidacao.NEGADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, TipoDecisao.NEGAR));
    }

    @Test
    @DisplayName("E-mail desconhecido, validado para toda a reuniao -> VALIDADO_REUNIAO")
    void validadoParaReuniaoToda() {
        assertEquals(StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, null));
    }

    @Test
    @DisplayName("E-mail desconhecido, negado para toda a reuniao -> NEGADO_REUNIAO")
    void negadoParaReuniaoToda() {
        assertEquals(StatusValidacao.NEGADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.NEGAR, null));
    }

    @Test
    @DisplayName("Cenario 'pessoa atrasada': decisao de reuniao tomada na Pauta 1 vale "
        + "automaticamente na Pauta 2, mesmo sem decisao especifica para ela")
    void decisaoDeReuniaoValePautasSeguintes() {
        // Simula: na Pauta 1 a secretaria marcou "aplicar para toda a reuniao".
        // Ao processar a Pauta 2 (sem nenhuma decisao de pauta registrada para
        // ela), o lookup por decisao de REUNIAO ja e' suficiente.
        assertEquals(StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, null));
    }

    @Test
    @DisplayName("Decisao de reuniao tem precedencia sobre uma decisao de pauta")
    void decisaoDeReuniaoTemPrecedencia() {
        assertEquals(StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, TipoDecisao.NEGAR));
    }

    @Test
    @DisplayName("Reconhecido-na-lista tem precedencia maxima sobre qualquer decisao manual")
    void reconhecidoTemPrecedenciaMaxima() {
        assertEquals(StatusValidacao.RECONHECIDO,
            CalculadoraStatusVoto.calcular(true, TipoDecisao.NEGAR, TipoDecisao.NEGAR));
    }

    @Test
    @DisplayName("Sobrecarga com EscopoDecisao.REUNIAO + VALIDAR")
    void sobrecargaComEscopoReuniao() {
        assertEquals(StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, EscopoDecisao.REUNIAO, TipoDecisao.VALIDAR));
    }

    @Test
    @DisplayName("Sobrecarga com EscopoDecisao.PAUTA + NEGAR")
    void sobrecargaComEscopoPauta() {
        assertEquals(StatusValidacao.NEGADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, EscopoDecisao.PAUTA, TipoDecisao.NEGAR));
    }

    @Test
    @DisplayName("Sobrecarga sem nenhuma decisao encontrada -> PENDENTE")
    void sobrecargaSemDecisao() {
        assertEquals(StatusValidacao.PENDENTE,
            CalculadoraStatusVoto.calcular(false, (EscopoDecisao) null, null));
    }
}
