package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.VotoImportado;
import br.ufu.conselhos.votos.model.enums.OrigemVoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VotoImportadoRepository extends JpaRepository<VotoImportado, Long> {

    List<VotoImportado> findByPautaIdOrderByIdAsc(Long pautaId);

    List<VotoImportado> findByPautaIdAndEmailVotanteIgnoreCase(Long pautaId, String email);

    boolean existsByPautaIdAndEmailVotanteIgnoreCase(Long pautaId, String email);

    /** Todos os votos ja importados desse e-mail, em qualquer pauta da reuniao - usado para
     * recalcular o status em todas as pautas quando uma decisao e' registrada/revisada. */
    List<VotoImportado> findByPauta_Reuniao_IdAndEmailVotanteIgnoreCase(Long reuniaoId, String email);

    /** Apaga só os votos de uma origem (reimportar a planilha nao deve apagar votos manuais). */
    void deleteByPautaIdAndOrigem(Long pautaId, OrigemVoto origem);

    void deleteByPautaId(Long pautaId);
}
