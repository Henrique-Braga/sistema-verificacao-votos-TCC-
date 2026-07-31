package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.RegistroPresenca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistroPresencaRepository extends JpaRepository<RegistroPresenca, Long> {

    /**
     * Um registro por pauta (upsert - ver
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService#registrarSnapshotParaPauta}):
     * o retrato numérico (quantos participantes, quantos conselheiros online)
     * da lista de presença da reunião no momento em que essa pauta foi votada
     * (ou teve sua presença recalculada), não um log de cada importação.
     */
    Optional<RegistroPresenca> findByPautaId(Long pautaId);

    List<RegistroPresenca> findByPauta_Reuniao_IdOrderByHorarioRegistroDesc(Long reuniaoId);
}
