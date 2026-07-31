package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.dto.ResumoOpcaoDTO;
import br.ufu.conselhos.votos.dto.VotoChatDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.Pauta;
import br.ufu.conselhos.votos.model.VotoChatAgregado;
import br.ufu.conselhos.votos.model.VotoImportado;
import br.ufu.conselhos.votos.repository.VotoChatAgregadoRepository;
import br.ufu.conselhos.votos.repository.VotoImportadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Regras da aba "Votos do chat": a secretaria não cadastra quem votou pelo
 * chat, só quantas pessoas escolheram cada opção (contagem agregada) - ver
 * {@link VotoChatAgregado}. Junto com {@link #resumo}, alimenta a
 * tabela/gráfico "quantidade de votos por opção" de uma pauta.
 */
@Service
public class VotoChatService {

    private final PautaService pautaService;
    private final VotoChatAgregadoRepository votoChatAgregadoRepository;
    private final VotoImportadoRepository votoImportadoRepository;

    public VotoChatService(PautaService pautaService,
                            VotoChatAgregadoRepository votoChatAgregadoRepository,
                            VotoImportadoRepository votoImportadoRepository) {
        this.pautaService = pautaService;
        this.votoChatAgregadoRepository = votoChatAgregadoRepository;
        this.votoImportadoRepository = votoImportadoRepository;
    }

    public List<VotoChatDTO> listar(Long pautaId) {
        return votoChatAgregadoRepository.findByPautaId(pautaId).stream()
            .map(VotoChatDTO::de)
            .toList();
    }

    /** Substitui todas as contagens do chat desta pauta pelas informadas (a secretaria edita a tabela inteira e salva). */
    @Transactional
    public List<VotoChatDTO> salvar(Long pautaId, List<VotoChatDTO> itens) {
        Pauta pauta = pautaService.buscarEntidade(pautaId);

        for (VotoChatDTO item : itens) {
            if (item.getOpcao() == null || item.getOpcao().isBlank()) {
                throw new RegraNegocioException("Toda opção do chat precisa de um nome.");
            }
            if (item.getQuantidade() < 0) {
                throw new RegraNegocioException("A quantidade de votos do chat não pode ser negativa.");
            }
        }

        votoChatAgregadoRepository.deleteByPautaId(pautaId);
        for (VotoChatDTO item : itens) {
            String opcao = item.getOpcao().trim();
            if (opcao.isBlank()) {
                continue;
            }
            VotoChatAgregado agregado = new VotoChatAgregado();
            agregado.setPauta(pauta);
            agregado.setOpcao(opcao);
            agregado.setQuantidade(item.getQuantidade());
            votoChatAgregadoRepository.save(agregado);
        }

        return listar(pautaId);
    }

    /**
     * Combina, por opção de voto, quantos votos válidos foram apurados
     * (planilha/cruzamento - votos pendentes ou negados não contam) com
     * quantos vieram do chat, e o total. As opções vêm, nessa ordem: as que
     * já apareceram nos votos apurados desta pauta, seguidas de quaisquer
     * opções extras que só existam na contagem do chat.
     */
    public List<ResumoOpcaoDTO> resumo(Long pautaId) {
        Map<String, Long> apurados = new LinkedHashMap<>();
        for (VotoImportado voto : votoImportadoRepository.findByPautaIdOrderByIdAsc(pautaId)) {
            if (voto.getStatus().isValido()) {
                apurados.merge(voto.getVoto(), 1L, Long::sum);
            }
        }

        Map<String, Integer> chat = new LinkedHashMap<>();
        for (VotoChatAgregado agregado : votoChatAgregadoRepository.findByPautaId(pautaId)) {
            chat.put(agregado.getOpcao(), agregado.getQuantidade());
        }

        List<ResumoOpcaoDTO> resumo = new java.util.ArrayList<>();
        for (Map.Entry<String, Long> entry : apurados.entrySet()) {
            long votosApurados = entry.getValue();
            int votosChat = chat.getOrDefault(entry.getKey(), 0);
            resumo.add(new ResumoOpcaoDTO(entry.getKey(), votosApurados, votosChat, votosApurados + votosChat));
        }
        for (Map.Entry<String, Integer> entry : chat.entrySet()) {
            if (apurados.containsKey(entry.getKey())) {
                continue;
            }
            resumo.add(new ResumoOpcaoDTO(entry.getKey(), 0L, entry.getValue(), entry.getValue()));
        }

        return resumo;
    }
}
