package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.Pauta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PautaRepository extends JpaRepository<Pauta, Long> {

    List<Pauta> findByReuniaoIdOrderByOrdemAsc(Long reuniaoId);
}
