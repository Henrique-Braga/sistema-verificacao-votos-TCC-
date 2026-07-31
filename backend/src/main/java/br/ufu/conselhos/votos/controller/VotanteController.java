package br.ufu.conselhos.votos.controller;

import br.ufu.conselhos.votos.dto.VotanteDTO;
import br.ufu.conselhos.votos.service.VotanteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Tela 1 - Cadastro de Votantes.
 *
 * <p>Aninhado sob a reuniao (mesmo padrao de {@code /api/reunioes/{id}/pautas}) porque a
 * lista de conselheiros pertence a UMA reuniao especifica - ver Javadoc de {@code Votante}.
 */
@RestController
@RequestMapping("/api/reunioes/{reuniaoId}/votantes")
public class VotanteController {

    private final VotanteService votanteService;

    public VotanteController(VotanteService votanteService) {
        this.votanteService = votanteService;
    }

    @GetMapping
    public List<VotanteDTO> listar(@PathVariable Long reuniaoId) {
        return votanteService.listar(reuniaoId);
    }

    @PostMapping(value = "/importar", consumes = "multipart/form-data")
    public List<VotanteDTO> importar(@PathVariable Long reuniaoId, @RequestParam("arquivo") MultipartFile arquivo) {
        return votanteService.importarPlanilha(reuniaoId, arquivo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VotanteDTO adicionarManual(@PathVariable Long reuniaoId, @Valid @RequestBody VotanteDTO dto) {
        return votanteService.adicionarManual(reuniaoId, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long reuniaoId, @PathVariable Long id) {
        votanteService.remover(reuniaoId, id);
    }
}
