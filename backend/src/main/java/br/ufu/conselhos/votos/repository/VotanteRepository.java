package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.Votante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VotanteRepository extends JpaRepository<Votante, Long> {

    /** Lista de conselheiros cadastrada para uma reuniao especifica - ver Javadoc de {@link Votante}. */
    List<Votante> findByReuniaoId(Long reuniaoId);

    Optional<Votante> findByReuniaoIdAndEmailIgnoreCase(Long reuniaoId, String email);

    boolean existsByReuniaoIdAndEmailIgnoreCase(Long reuniaoId, String email);

    List<Votante> findByReuniaoIdAndAtivoTrue(Long reuniaoId);
}
