package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.DecisaoManual;
import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DecisaoManualRepository extends JpaRepository<DecisaoManual, Long> {

    /** Decisao valendo para TODA a reuniao (pauta fica nula nesse caso). */
    Optional<DecisaoManual> findByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(
            Long reuniaoId, String email, EscopoDecisao escopo);

    /** Decisao valendo apenas para uma pauta especifica. */
    Optional<DecisaoManual> findByPautaIdAndEmailVotanteIgnoreCaseAndEscopo(
            Long pautaId, String email, EscopoDecisao escopo);

    /**
     * Todas as decisões (qualquer escopo) da reunião, mais recente primeiro -
     * usada tanto pelo histórico de decisões quanto por
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService#listarConselheirosAptos}
     * pra montar a "Lista de conselheiros aptos" (cadastro + validações/negações
     * feitas durante esta reunião especificamente).
     */
    List<DecisaoManual> findByReuniaoIdOrderByDataHoraDesc(Long reuniaoId);

    /**
     * Todas as decisões (qualquer escopo, PAUTA ou REUNIAO) de um identificador
     * dentro da reunião. Usado por
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService} para migrar
     * decisões já tomadas para um identificador por NOME (pop-up de presença)
     * quando essa mesma pessoa é reconhecida por e-mail depois (ela votou) -
     * sem isso, a decisão antiga "ficaria pra trás" presa ao nome, e a pessoa
     * pareceria pendente de novo sob o e-mail.
     */
    List<DecisaoManual> findByReuniaoIdAndEmailVotanteIgnoreCase(Long reuniaoId, String email);

    /**
     * Remove a(s) decisao(oes) de um e-mail num dado escopo, dentro da reuniao.
     * Usado quando a secretaria revisa uma decisao e troca de escopo (ex.: tinha
     * "reuniao toda" e agora quer limitar a "so esta pauta", ou vice-versa) -
     * sem isso, a decisao antiga no escopo anterior ficaria "esquecida" no banco
     * e continuaria valendo (REUNIAO tem precedencia sobre PAUTA no calculo do
     * status, entao uma REUNIAO antiga esquecida sempre venceria a PAUTA nova).
     */
    void deleteByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(Long reuniaoId, String email, EscopoDecisao escopo);
}
