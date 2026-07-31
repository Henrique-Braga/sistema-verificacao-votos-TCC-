package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.core.CalculadoraStatusVoto;
import br.ufu.conselhos.votos.core.NormalizadorTexto;
import br.ufu.conselhos.votos.model.DecisaoManual;
import br.ufu.conselhos.votos.model.Votante;
import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.repository.DecisaoManualRepository;
import br.ufu.conselhos.votos.repository.VotanteRepository;
import org.springframework.stereotype.Service;

/**
 * Servico dedicado a uma pergunta central, reaproveitada pelo cruzamento de
 * votos e pela lista de presenca: "este identificador (e-mail ou nome) esta
 * reconhecido como conselheiro apto a votar?". Isolado em sua propria classe
 * porque essa e' a verificacao mais importante de todo o sistema - vale a
 * pena deixa-la explicita e facil de testar isoladamente.
 *
 * <p>O identificador pode ser um e-mail (planilha de votos, sempre; planilha
 * de presenca, quando disponivel) ou um nome completo (relatorio de presenca
 * do Teams, quando nao inclui e-mail - ver
 * {@link PlanilhaService#lerParticipantesPresenca}). A regra e' simples: se o
 * texto contem "@", e' tratado como e-mail; caso contrario, e' comparado por
 * nome (ignorando acentos, caixa e espacos extras).
 */
@Service
public class ReconhecimentoVotanteService {

    private final VotanteRepository votanteRepository;
    private final DecisaoManualRepository decisaoManualRepository;

    public ReconhecimentoVotanteService(VotanteRepository votanteRepository,
                                         DecisaoManualRepository decisaoManualRepository) {
        this.votanteRepository = votanteRepository;
        this.decisaoManualRepository = decisaoManualRepository;
    }

    /**
     * Só olha a lista de conselheiros cadastrada NESTA reuniao - não considera decisões
     * manuais da secretaria, nem a lista de conselheiros de outras reunioes (cada reuniao
     * tem a sua própria lista - ver Javadoc de {@link Votante}).
     */
    public boolean estaNaListaDeVotantes(Long reuniaoId, String identificador) {
        if (identificador == null || identificador.isBlank()) {
            return false;
        }
        if (identificador.contains("@")) {
            return votanteRepository.findByReuniaoIdAndEmailIgnoreCase(reuniaoId, identificador)
                .map(Votante::isAtivo)
                .orElse(false);
        }
        String alvo = NormalizadorTexto.normalizar(identificador);
        return votanteRepository.findByReuniaoIdAndAtivoTrue(reuniaoId).stream()
            .anyMatch(v -> NormalizadorTexto.normalizar(v.getNome()).equals(alvo));
    }

    /**
     * Se o identificador for um NOME (sem "@") que corresponde ao nome de um
     * conselheiro cadastrado NESTA reuniao, devolve o e-mail desse conselheiro; caso
     * contrário, devolve o próprio identificador sem alteração.
     *
     * <p>Existe para a lista de presença não cadastrar a mesma pessoa duas
     * vezes só porque ela apareceu por nome numa importação (relatório de
     * presença do Teams, que não traz e-mail) e por e-mail em outra (ela
     * votou, e a planilha de votos sempre traz e-mail) - ver
     * {@link PresencaGeralService}. Sem essa canonicalização, "Fulano de Tal"
     * e "fulano.detal@ufu.br" seriam tratados como duas pessoas diferentes,
     * mesmo sendo o mesmo conselheiro cadastrado.
     */
    public String canonicalizarIdentificador(Long reuniaoId, String identificador) {
        if (identificador == null || identificador.isBlank() || identificador.contains("@")) {
            return identificador;
        }
        String alvo = NormalizadorTexto.normalizar(identificador);
        return votanteRepository.findByReuniaoId(reuniaoId).stream()
            .filter(v -> NormalizadorTexto.normalizar(v.getNome()).equals(alvo))
            .map(v -> v.getEmail().toLowerCase())
            .findFirst()
            .orElse(identificador);
    }

    /**
     * Calcula o status "oficial" de um identificador (e-mail ou nome) para uma
     * pauta/reuniao, consultando, nessa ordem de precedencia: lista de
     * conselheiros cadastrada -> decisao manual para a reuniao toda -> decisao
     * manual so para esta pauta -> pendente (ver {@link CalculadoraStatusVoto}).
     *
     * <p>Usado tanto para o cruzamento de votos (Apuração de Votação) quanto
     * para saber se um participante da lista de presença tem direito a voto -
     * as duas telas compartilham exatamente a mesma regra e as mesmas decisões
     * manuais da secretaria, para que uma decisão tomada num lugar valha
     * automaticamente no outro.
     */
    public StatusValidacao calcularStatus(Long reuniaoId, Long pautaId, String identificador) {
        boolean reconhecido = estaNaListaDeVotantes(reuniaoId, identificador);

        DecisaoManual decisaoReuniao = decisaoManualRepository
            .findByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(reuniaoId, identificador, EscopoDecisao.REUNIAO)
            .orElse(null);
        if (decisaoReuniao != null) {
            return CalculadoraStatusVoto.calcular(reconhecido, EscopoDecisao.REUNIAO, decisaoReuniao.getDecisao());
        }

        DecisaoManual decisaoPauta = decisaoManualRepository
            .findByPautaIdAndEmailVotanteIgnoreCaseAndEscopo(pautaId, identificador, EscopoDecisao.PAUTA)
            .orElse(null);
        if (decisaoPauta != null) {
            return CalculadoraStatusVoto.calcular(reconhecido, EscopoDecisao.PAUTA, decisaoPauta.getDecisao());
        }

        return CalculadoraStatusVoto.calcular(reconhecido, (EscopoDecisao) null, null);
    }
}
