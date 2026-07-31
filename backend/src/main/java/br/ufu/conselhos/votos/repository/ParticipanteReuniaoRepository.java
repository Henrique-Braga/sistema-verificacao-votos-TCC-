package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.ParticipanteReuniao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipanteReuniaoRepository extends JpaRepository<ParticipanteReuniao, Long> {

    List<ParticipanteReuniao> findByReuniaoIdOrderByNomeExibicaoAsc(Long reuniaoId);

    boolean existsByReuniaoIdAndIdentificadorIgnoreCase(Long reuniaoId, String identificador);

    /**
     * Busca a(s) linha(s) de um identificador dentro da reunião - usado por
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService#registrarParticipanteApartirDeVoto}
     * para achar uma linha de presença por NOME já existente (relatório do
     * Teams, sem e-mail) e "promovê-la" para o e-mail de quem votou, em vez
     * de cadastrar a mesma pessoa duas vezes.
     *
     * <p>Devolve uma LISTA (não um resultado único) de propósito: o
     * identificador tem uma constraint de unicidade na entidade, mas ela é
     * sensível a maiúsculas/minúsculas no banco, enquanto a comparação aqui é
     * "IgnoreCase" - então, se alguma dupla ficou gravada com variação de
     * caixa (dado antigo, de antes desta verificação existir), uma busca por
     * resultado único quebraria com "Query did not return a unique result".
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService#buscarUnicoPorIdentificador}
     * trata (e conserta) esse caso.
     */
    List<ParticipanteReuniao> findAllByReuniaoIdAndIdentificadorIgnoreCase(Long reuniaoId, String identificador);
}
