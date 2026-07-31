package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.VotoChatAgregado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VotoChatAgregadoRepository extends JpaRepository<VotoChatAgregado, Long> {

    List<VotoChatAgregado> findByPautaId(Long pautaId);

    Optional<VotoChatAgregado> findByPautaIdAndOpcaoIgnoreCase(Long pautaId, String opcao);

    void deleteByPautaId(Long pautaId);
}
