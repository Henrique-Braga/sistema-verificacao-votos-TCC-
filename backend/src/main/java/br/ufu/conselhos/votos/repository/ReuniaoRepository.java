package br.ufu.conselhos.votos.repository;

import br.ufu.conselhos.votos.model.Reuniao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReuniaoRepository extends JpaRepository<Reuniao, Long> {

    List<Reuniao> findAllByOrderByDataDescHorarioDesc();
}
