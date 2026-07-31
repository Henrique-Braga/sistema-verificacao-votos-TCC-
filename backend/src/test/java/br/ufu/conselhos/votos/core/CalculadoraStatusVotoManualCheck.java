package br.ufu.conselhos.votos.core;

import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;

/**
 * Verificacao manual e executavel (sem JUnit/Maven) da logica de cruzamento,
 * cobrindo todos os cenarios demonstrados no mockup aprovado:
 *
 *  - e-mail reconhecido na lista de votantes
 *  - e-mail desconhecido, ainda sem decisao (pendente -> dispara pop-up)
 *  - e-mail desconhecido, validado/negado so para a pauta atual
 *  - e-mail desconhecido, validado/negado para a reuniao inteira
 *    (precisa continuar valendo em uma pauta seguinte da mesma reuniao,
 *    mesmo sem nenhuma decisao especifica registrada para ELA)
 *  - precedencia: reconhecido-na-lista sempre vence qualquer decisao manual
 *
 * Existe uma versao equivalente em JUnit (CalculadoraStatusVotoTest, no pacote
 * de testes "service"), que sera' executada normalmente via `mvn test` assim
 * que o projeto for aberto com acesso a internet. Esta classe aqui foi criada
 * para poder validar a logica AGORA, com "javac"/"java" puro, sem depender de
 * nenhum download de dependencia.
 */
public class CalculadoraStatusVotoManualCheck {

    private static int totalTestes = 0;
    private static int falhas = 0;

    public static void main(String[] args) {

        // 1) Reconhecido na lista -> sempre RECONHECIDO, mesmo sem nenhuma decisao manual.
        verificar(
            "e-mail reconhecido, sem decisoes",
            StatusValidacao.RECONHECIDO,
            CalculadoraStatusVoto.calcular(true, (TipoDecisao) null, null)
        );

        // 2) Nao reconhecido, sem nenhuma decisao -> PENDENTE (deve disparar o pop-up).
        verificar(
            "e-mail desconhecido, sem nenhuma decisao ainda",
            StatusValidacao.PENDENTE,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, null)
        );

        // 3) Nao reconhecido, validado so para esta pauta.
        verificar(
            "e-mail desconhecido, validado so para esta pauta",
            StatusValidacao.VALIDADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, TipoDecisao.VALIDAR)
        );

        // 4) Nao reconhecido, negado so para esta pauta.
        verificar(
            "e-mail desconhecido, negado so para esta pauta",
            StatusValidacao.NEGADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, (TipoDecisao) null, TipoDecisao.NEGAR)
        );

        // 5) Nao reconhecido, validado para toda a reuniao (mesmo sem decisao de pauta).
        verificar(
            "e-mail desconhecido, validado para toda a reuniao",
            StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, null)
        );

        // 6) Nao reconhecido, negado para toda a reuniao.
        verificar(
            "e-mail desconhecido, negado para toda a reuniao",
            StatusValidacao.NEGADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.NEGAR, null)
        );

        // 7) CENARIO-CHAVE do "pessoa atrasada": decisao de reuniao foi tomada na
        //    Pauta 1 (validar para toda a reuniao); ao processar a Pauta 2, mesmo
        //    SEM nenhuma decisao de pauta especifica para a Pauta 2, o voto ja
        //    deve vir como valido, sem novo pop-up.
        verificar(
            "pessoa atrasada: decisao de reuniao da Pauta 1 vale automaticamente na Pauta 2",
            StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, null)
        );

        // 8) Precedencia: decisao de reuniao vale MESMO que exista (hipoteticamente)
        //    uma decisao de pauta diferente - reuniao tem prioridade sobre pauta.
        verificar(
            "decisao de reuniao tem precedencia sobre decisao de pauta",
            StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, TipoDecisao.VALIDAR, TipoDecisao.NEGAR)
        );

        // 9) Precedencia maxima: reconhecido-na-lista vence qualquer decisao manual,
        //    inclusive uma negativa (nao deveria acontecer na pratica, mas a regra
        //    de precedencia precisa ser robusta a esse caso).
        verificar(
            "reconhecido-na-lista tem precedencia sobre qualquer decisao manual",
            StatusValidacao.RECONHECIDO,
            CalculadoraStatusVoto.calcular(true, TipoDecisao.NEGAR, TipoDecisao.NEGAR)
        );

        // 10) Sobrecarga com EscopoDecisao (usada pelos servicos reais, que consultam
        //     o repositorio de DecisaoManual e recebem escopo + decisao de uma vez).
        verificar(
            "sobrecarga com EscopoDecisao.REUNIAO + VALIDAR",
            StatusValidacao.VALIDADO_REUNIAO,
            CalculadoraStatusVoto.calcular(false, EscopoDecisao.REUNIAO, TipoDecisao.VALIDAR)
        );
        verificar(
            "sobrecarga com EscopoDecisao.PAUTA + NEGAR",
            StatusValidacao.NEGADO_PAUTA,
            CalculadoraStatusVoto.calcular(false, EscopoDecisao.PAUTA, TipoDecisao.NEGAR)
        );
        verificar(
            "sobrecarga sem nenhuma decisao encontrada (escopo e decisao nulos)",
            StatusValidacao.PENDENTE,
            CalculadoraStatusVoto.calcular(false, (EscopoDecisao) null, null)
        );

        System.out.println();
        System.out.println("=====================================================");
        System.out.println(totalTestes + " verificacoes executadas, " + falhas + " falha(s).");
        System.out.println("=====================================================");

        if (falhas > 0) {
            System.exit(1);
        }
    }

    private static void verificar(String descricao, StatusValidacao esperado, StatusValidacao obtido) {
        totalTestes++;
        boolean ok = esperado == obtido;
        if (!ok) {
            falhas++;
        }
        System.out.printf("[%s] %s%n    esperado=%s  obtido=%s%n",
            ok ? "OK " : "FALHOU", descricao, esperado, obtido);
    }
}
