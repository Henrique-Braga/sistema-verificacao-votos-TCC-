package br.ufu.conselhos.votos.controller;

import br.ufu.conselhos.votos.dto.ConselheiroAptoDTO;
import br.ufu.conselhos.votos.dto.DecisaoRequestDTO;
import br.ufu.conselhos.votos.dto.ParticipanteManualRequestDTO;
import br.ufu.conselhos.votos.dto.PresencaGeralResponseDTO;
import br.ufu.conselhos.votos.service.CruzamentoVotosService;
import br.ufu.conselhos.votos.service.PresencaGeralService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Tela 2 (Processar Votos e Presenças) - a lista de presença da reunião:
 * uma lista só, não presa a nenhuma pauta específica. Existe para a
 * secretaria poder conferir quem está presente a qualquer momento da
 * reunião (por exemplo, logo no início, antes mesmo de a primeira pauta ser
 * cadastrada ou votada), sem precisar selecionar uma pauta primeiro. O
 * histórico por pauta (quantos participantes/conselheiros online em cada
 * uma) fica em {@code GET /api/reunioes/{id}/presenca}, servido por
 * {@link ReuniaoController#listarPresenca} - ver Javadoc de
 * {@link PresencaGeralService} pra entender como as duas coisas se conectam.
 */
@RestController
@RequestMapping("/api/reunioes/{reuniaoId}/presenca-geral")
public class PresencaGeralController {

    private final PresencaGeralService presencaGeralService;
    private final CruzamentoVotosService cruzamentoVotosService;

    public PresencaGeralController(PresencaGeralService presencaGeralService,
                                    CruzamentoVotosService cruzamentoVotosService) {
        this.presencaGeralService = presencaGeralService;
        this.cruzamentoVotosService = cruzamentoVotosService;
    }

    @PostMapping(value = "/importar", consumes = "multipart/form-data")
    public PresencaGeralResponseDTO importar(@PathVariable Long reuniaoId,
                                              @RequestParam("arquivo") MultipartFile arquivo) {
        return presencaGeralService.importar(reuniaoId, arquivo);
    }

    @GetMapping
    public PresencaGeralResponseDTO buscarAtual(@PathVariable Long reuniaoId) {
        return presencaGeralService.buscarAtual(reuniaoId);
    }

    @PostMapping("/participantes")
    public PresencaGeralResponseDTO adicionarManual(@PathVariable Long reuniaoId,
                                                      @Valid @RequestBody ParticipanteManualRequestDTO dto) {
        return presencaGeralService.adicionarManual(reuniaoId, dto.getIdentificador());
    }

    @DeleteMapping("/participantes/{participanteId}")
    public PresencaGeralResponseDTO remover(@PathVariable Long reuniaoId, @PathVariable Long participanteId) {
        return presencaGeralService.remover(reuniaoId, participanteId);
    }

    /**
     * Decisão manual (validar/negar) para alguém não reconhecido, encontrado
     * na checagem geral - só pode valer para a reunião toda, já que não há
     * pauta para restringir a decisão (ver
     * {@link CruzamentoVotosService#registrarDecisaoGeral}).
     */
    @PostMapping("/decisao")
    public PresencaGeralResponseDTO registrarDecisao(@PathVariable Long reuniaoId,
                                                       @Valid @RequestBody DecisaoRequestDTO dto) {
        cruzamentoVotosService.registrarDecisaoGeral(reuniaoId, dto);
        return presencaGeralService.buscarAtual(reuniaoId);
    }

    /**
     * "Lista de conselheiros aptos" desta reunião: conselheiros cadastrados
     * (Tela 1) + quem foi validado/negado especificamente nesta reunião via
     * pop-up (presença ou votos) - ver Javadoc de
     * {@link PresencaGeralService#listarConselheirosAptos}.
     */
    @GetMapping("/conselheiros-aptos")
    public List<ConselheiroAptoDTO> listarConselheirosAptos(@PathVariable Long reuniaoId) {
        return presencaGeralService.listarConselheirosAptos(reuniaoId);
    }

    @GetMapping("/conselheiros-aptos/exportar")
    public ResponseEntity<byte[]> exportarConselheirosAptos(@PathVariable Long reuniaoId) {
        byte[] csv = presencaGeralService.exportarConselheirosAptosCsv(reuniaoId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=reuniao_" + reuniaoId + "_conselheiros_aptos.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }
}
