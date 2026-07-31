package br.ufu.conselhos.votos.controller;

import br.ufu.conselhos.votos.dto.DecisaoRequestDTO;
import br.ufu.conselhos.votos.dto.ImportarVotosResponseDTO;
import br.ufu.conselhos.votos.dto.LinhaVotacaoDTO;
import br.ufu.conselhos.votos.dto.ResumoOpcaoDTO;
import br.ufu.conselhos.votos.dto.VotoChatDTO;
import br.ufu.conselhos.votos.dto.VotoManualRequestDTO;
import br.ufu.conselhos.votos.dto.VotoResultadoDTO;
import br.ufu.conselhos.votos.service.CruzamentoVotosService;
import br.ufu.conselhos.votos.service.VotoChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Tela 2 (Processar Votos e Presenças), aba "Apuração de Votação" - o coração do sistema. */
@RestController
@RequestMapping("/api/pautas/{pautaId}/votos")
public class CruzamentoController {

    private final CruzamentoVotosService cruzamentoVotosService;
    private final VotoChatService votoChatService;

    public CruzamentoController(CruzamentoVotosService cruzamentoVotosService, VotoChatService votoChatService) {
        this.cruzamentoVotosService = cruzamentoVotosService;
        this.votoChatService = votoChatService;
    }

    @PostMapping(value = "/importar", consumes = "multipart/form-data")
    public ImportarVotosResponseDTO importar(@PathVariable Long pautaId,
                                              @RequestParam("arquivo") MultipartFile arquivo) {
        return cruzamentoVotosService.importarVotos(pautaId, arquivo);
    }

    @GetMapping
    public List<VotoResultadoDTO> listar(@PathVariable Long pautaId) {
        return cruzamentoVotosService.listarResultado(pautaId);
    }

    @PostMapping("/decisao")
    public List<VotoResultadoDTO> registrarDecisao(@PathVariable Long pautaId,
                                                     @Valid @RequestBody DecisaoRequestDTO dto) {
        return cruzamentoVotosService.registrarDecisao(pautaId, dto);
    }

    /** Cadastra na mão o voto de alguém que não veio na planilha (ex.: votou pelo chat). */
    @PostMapping("/manual")
    public List<VotoResultadoDTO> registrarVotoManual(@PathVariable Long pautaId,
                                                         @Valid @RequestBody VotoManualRequestDTO dto) {
        return cruzamentoVotosService.registrarVotoManual(pautaId, dto);
    }

    /** Lista as contagens do chat cadastradas para esta pauta. */
    @GetMapping("/chat")
    public List<VotoChatDTO> listarChat(@PathVariable Long pautaId) {
        return votoChatService.listar(pautaId);
    }

    /** Substitui as contagens do chat desta pauta pelas informadas. */
    @PutMapping("/chat")
    public List<VotoChatDTO> salvarChat(@PathVariable Long pautaId, @RequestBody List<VotoChatDTO> itens) {
        return votoChatService.salvar(pautaId, itens);
    }

    /** Tabela/gráfico "quantidade de votos por opção": apurados (válidos) + chat + total. */
    @GetMapping("/resumo")
    public List<ResumoOpcaoDTO> resumo(@PathVariable Long pautaId) {
        return votoChatService.resumo(pautaId);
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@PathVariable Long pautaId) {
        byte[] csv = cruzamentoVotosService.exportarValidadosCsv(pautaId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=pauta_" + pautaId + "_votos_validados.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }

    /**
     * "Lista de votação" desta pauta: dentre os conselheiros aptos a votar
     * aqui, o voto de cada um, ou "não votou" - ver Javadoc de
     * {@link br.ufu.conselhos.votos.service.PresencaGeralService#listarVotacaoPorPauta}.
     */
    @GetMapping("/lista-votacao")
    public List<LinhaVotacaoDTO> listarVotacao(@PathVariable Long pautaId) {
        return cruzamentoVotosService.listarVotacao(pautaId);
    }
}
