package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.dto.PautaDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.Pauta;
import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.repository.PautaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Regras da Tela 3 (Reunioes e Pautas) referentes as pautas de cada reuniao. */
@Service
public class PautaService {

    private final PautaRepository pautaRepository;
    private final ReuniaoService reuniaoService;

    public PautaService(PautaRepository pautaRepository, ReuniaoService reuniaoService) {
        this.pautaRepository = pautaRepository;
        this.reuniaoService = reuniaoService;
    }

    public List<PautaDTO> listarPorReuniao(Long reuniaoId) {
        return pautaRepository.findByReuniaoIdOrderByOrdemAsc(reuniaoId).stream().map(PautaDTO::de).toList();
    }

    Pauta buscarEntidade(Long id) {
        return pautaRepository.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Pauta nao encontrada."));
    }

    public PautaDTO buscarPorId(Long id) {
        return PautaDTO.de(buscarEntidade(id));
    }

    @Transactional
    public PautaDTO criar(Long reuniaoId, PautaDTO dto) {
        Reuniao reuniao = reuniaoService.buscarEntidade(reuniaoId);

        Pauta pauta = new Pauta();
        pauta.setReuniao(reuniao);
        pauta.setTitulo(dto.getTitulo());
        pauta.setDescricao(dto.getDescricao());
        pauta.setOrdem(pautaRepository.findByReuniaoIdOrderByOrdemAsc(reuniaoId).size() + 1);

        return PautaDTO.de(pautaRepository.save(pauta));
    }
}
