package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.dto.VotanteDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.model.Votante;
import br.ufu.conselhos.votos.repository.VotanteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Regras da Tela 1 (Cadastro de Votantes): importar a planilha institucional
 * com nome + e-mail de cada integrante habilitado a votar, e gerenciar essa
 * lista manualmente quando necessario.
 *
 * <p>A lista de conselheiros pertence a UMA reuniao especifica (ver Javadoc de
 * {@link Votante}) - por isso todo metodo aqui exige um {@code reuniaoId}.
 * Isso e' proposital: remover alguem da lista de uma reuniao nunca afeta
 * outras reunioes.
 */
@Service
public class VotanteService {

    private final VotanteRepository votanteRepository;
    private final PlanilhaService planilhaService;
    private final ReuniaoService reuniaoService;
    private final String dominioEmailInstitucional;

    public VotanteService(VotanteRepository votanteRepository,
                           PlanilhaService planilhaService,
                           ReuniaoService reuniaoService,
                           @Value("${sistema.dominio-email-institucional}") String dominioEmailInstitucional) {
        this.votanteRepository = votanteRepository;
        this.planilhaService = planilhaService;
        this.reuniaoService = reuniaoService;
        this.dominioEmailInstitucional = dominioEmailInstitucional;
    }

    public List<VotanteDTO> listar(Long reuniaoId) {
        return votanteRepository.findByReuniaoId(reuniaoId).stream().map(VotanteDTO::de).toList();
    }

    /**
     * Importa a planilha inicial de votantes PARA UMA REUNIAO ESPECIFICA. Os
     * e-mails ja cadastrados NESSA reuniao sao atualizados (nome/reativados);
     * os novos sao inseridos. Nenhum votante existente e' removido
     * automaticamente por uma nova importacao - a secretaria precisa
     * desativar/remover manualmente quem nao deve mais poder votar.
     */
    @Transactional
    public List<VotanteDTO> importarPlanilha(Long reuniaoId, MultipartFile arquivo) {
        Reuniao reuniao = reuniaoService.buscarEntidade(reuniaoId);
        List<PlanilhaService.LinhaVotante> linhas = planilhaService.lerVotantes(arquivo);
        if (linhas.isEmpty()) {
            throw new RegraNegocioException("A planilha enviada nao contem nenhum votante valido.");
        }

        for (PlanilhaService.LinhaVotante linha : linhas) {
            validarDominioInstitucional(linha.email());

            votanteRepository.findByReuniaoIdAndEmailIgnoreCase(reuniaoId, linha.email())
                .map(existente -> {
                    existente.setNome(linha.nome());
                    existente.setAtivo(true);
                    return votanteRepository.save(existente);
                })
                .orElseGet(() -> {
                    Votante novo = new Votante();
                    novo.setReuniao(reuniao);
                    novo.setNome(linha.nome());
                    novo.setEmail(linha.email());
                    novo.setAtivo(true);
                    return votanteRepository.save(novo);
                });
        }

        return listar(reuniaoId);
    }

    @Transactional
    public VotanteDTO adicionarManual(Long reuniaoId, VotanteDTO dto) {
        Reuniao reuniao = reuniaoService.buscarEntidade(reuniaoId);
        validarDominioInstitucional(dto.getEmail());
        if (votanteRepository.existsByReuniaoIdAndEmailIgnoreCase(reuniaoId, dto.getEmail())) {
            throw new RegraNegocioException("Ja existe um votante cadastrado com este e-mail nesta reuniao.");
        }
        Votante votante = new Votante();
        votante.setReuniao(reuniao);
        votante.setNome(dto.getNome());
        votante.setEmail(dto.getEmail().toLowerCase());
        votante.setAtivo(true);
        return VotanteDTO.de(votanteRepository.save(votante));
    }

    /** Remove um conselheiro só da lista DESTA reuniao - nunca afeta outras reunioes. */
    @Transactional
    public void remover(Long reuniaoId, Long id) {
        Votante votante = votanteRepository.findById(id)
            .filter(v -> v.getReuniao().getId().equals(reuniaoId))
            .orElseThrow(() -> new RegraNegocioException("Votante nao encontrado nesta reuniao."));
        votanteRepository.delete(votante);
    }

    private void validarDominioInstitucional(String email) {
        if (email == null || !email.toLowerCase().endsWith(dominioEmailInstitucional.toLowerCase())) {
            throw new RegraNegocioException(
                "E-mail \"" + email + "\" nao e' institucional (esperado dominio " + dominioEmailInstitucional + ").");
        }
    }
}
