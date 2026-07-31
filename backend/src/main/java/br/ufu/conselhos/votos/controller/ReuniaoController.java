package br.ufu.conselhos.votos.controller;

import br.ufu.conselhos.votos.dto.PautaDTO;
import br.ufu.conselhos.votos.dto.RegistroPresencaDTO;
import br.ufu.conselhos.votos.dto.ReuniaoDTO;
import br.ufu.conselhos.votos.service.PautaService;
import br.ufu.conselhos.votos.service.PresencaGeralService;
import br.ufu.conselhos.votos.service.ReuniaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Tela 3 - Reunioes e Pautas (e o historico de presenca agregado por reuniao). */
@RestController
@RequestMapping("/api/reunioes")
public class ReuniaoController {

    private final ReuniaoService reuniaoService;
    private final PautaService pautaService;
    private final PresencaGeralService presencaGeralService;

    public ReuniaoController(ReuniaoService reuniaoService, PautaService pautaService, PresencaGeralService presencaGeralService) {
        this.reuniaoService = reuniaoService;
        this.pautaService = pautaService;
        this.presencaGeralService = presencaGeralService;
    }

    @GetMapping
    public List<ReuniaoDTO> listar() {
        return reuniaoService.listar();
    }

    @GetMapping("/{id}")
    public ReuniaoDTO buscar(@PathVariable Long id) {
        return reuniaoService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReuniaoDTO criar(@Valid @RequestBody ReuniaoDTO dto) {
        return reuniaoService.criar(dto);
    }

    @GetMapping("/{id}/pautas")
    public List<PautaDTO> listarPautas(@PathVariable Long id) {
        return pautaService.listarPorReuniao(id);
    }

    @PostMapping("/{id}/pautas")
    @ResponseStatus(HttpStatus.CREATED)
    public PautaDTO criarPauta(@PathVariable Long id, @Valid @RequestBody PautaDTO dto) {
        PautaDTO criada = pautaService.criar(id, dto);
        // Já grava um primeiro retrato de presença pra essa pauta nova, a partir
        // de quem já está na lista de presença da reunião até agora.
        presencaGeralService.registrarSnapshotParaPauta(criada.getId());
        return criada;
    }

    @GetMapping("/{id}/presenca")
    public List<RegistroPresencaDTO> listarPresenca(@PathVariable Long id) {
        return presencaGeralService.listarHistoricoPorReuniao(id);
    }
}
