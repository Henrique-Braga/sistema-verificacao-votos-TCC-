package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.dto.ReuniaoDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.repository.ReuniaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Regras da Tela 3 (Reunioes e Pautas) referentes ao cadastro de reunioes. */
@Service
public class ReuniaoService {

    private final ReuniaoRepository reuniaoRepository;

    public ReuniaoService(ReuniaoRepository reuniaoRepository) {
        this.reuniaoRepository = reuniaoRepository;
    }

    public List<ReuniaoDTO> listar() {
        return reuniaoRepository.findAllByOrderByDataDescHorarioDesc().stream().map(ReuniaoDTO::de).toList();
    }

    public ReuniaoDTO buscarPorId(Long id) {
        return ReuniaoDTO.de(buscarEntidade(id));
    }

    Reuniao buscarEntidade(Long id) {
        return reuniaoRepository.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Reuniao nao encontrada."));
    }

    @Transactional
    public ReuniaoDTO criar(ReuniaoDTO dto) {
        Reuniao reuniao = new Reuniao();
        reuniao.setConselho(dto.getConselho());
        reuniao.setData(dto.getData());
        reuniao.setHorario(dto.getHorario());
        reuniao.setLinkTeams(dto.getLinkTeams());
        return ReuniaoDTO.de(reuniaoRepository.save(reuniao));
    }
}
