package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.core.CalculadoraStatusVoto;
import br.ufu.conselhos.votos.core.NormalizadorTexto;
import br.ufu.conselhos.votos.dto.DecisaoRequestDTO;
import br.ufu.conselhos.votos.dto.ImportarVotosResponseDTO;
import br.ufu.conselhos.votos.dto.LinhaVotacaoDTO;
import br.ufu.conselhos.votos.dto.VotoManualRequestDTO;
import br.ufu.conselhos.votos.dto.VotoResultadoDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.DecisaoManual;
import br.ufu.conselhos.votos.model.Pauta;
import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.model.VotoImportado;
import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.OrigemVoto;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;
import br.ufu.conselhos.votos.repository.DecisaoManualRepository;
import br.ufu.conselhos.votos.repository.ReuniaoRepository;
import br.ufu.conselhos.votos.repository.VotoImportadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Coracao do sistema (Tela 2 - aba "Apuração de Votação"): importa a planilha
 * de votos de uma pauta, cruza cada e-mail com a lista de votantes cadastrada
 * e com as decisoes manuais ja tomadas pela secretaria, e devolve o resultado
 * junto com a fila de pendencias que ainda precisam de uma decisao (e' essa
 * fila que o front-end usa para abrir o pop-up de validacao, um e-mail por
 * vez, igual ao mockup aprovado).
 *
 * Importante: o sistema NUNCA impede o registro do voto em si - ele apenas
 * sinaliza e aguarda uma decisao humana da secretaria sobre a validade do
 * voto na apuracao final da pauta.
 */
@Service
public class CruzamentoVotosService {

    private final PautaService pautaService;
    private final PlanilhaService planilhaService;
    private final VotoImportadoRepository votoImportadoRepository;
    private final DecisaoManualRepository decisaoManualRepository;
    private final ReconhecimentoVotanteService reconhecimentoVotanteService;
    private final PresencaGeralService presencaGeralService;
    private final ReuniaoRepository reuniaoRepository;

    public CruzamentoVotosService(PautaService pautaService,
                                   PlanilhaService planilhaService,
                                   VotoImportadoRepository votoImportadoRepository,
                                   DecisaoManualRepository decisaoManualRepository,
                                   ReconhecimentoVotanteService reconhecimentoVotanteService,
                                   PresencaGeralService presencaGeralService,
                                   ReuniaoRepository reuniaoRepository) {
        this.pautaService = pautaService;
        this.planilhaService = planilhaService;
        this.votoImportadoRepository = votoImportadoRepository;
        this.decisaoManualRepository = decisaoManualRepository;
        this.reconhecimentoVotanteService = reconhecimentoVotanteService;
        this.presencaGeralService = presencaGeralService;
        this.reuniaoRepository = reuniaoRepository;
    }

    /**
     * Importa a planilha de votos da pauta. Reimportar recomeça do zero, mas
     * apenas os votos de origem PLANILHA - votos cadastrados manualmente
     * (ex.: voto do chat) sobrevivem a reimportações. Se um e-mail já tem um
     * voto manual cadastrado nesta pauta, a linha da planilha para esse
     * e-mail é ignorada (o cadastro manual, feito conscientemente pela
     * secretaria, tem prioridade).
     *
     * Cada e-mail encontrado também é automaticamente adicionado à lista de
     * presença da reunião, caso ainda não conste nela (ver
     * {@link PresencaGeralService#registrarParticipanteApartirDeVoto}), e o
     * retrato de presença desta pauta ({@link PresencaGeralService#registrarSnapshotParaPauta})
     * é recalculado ao final.
     */
    @Transactional
    public ImportarVotosResponseDTO importarVotos(Long pautaId, MultipartFile arquivo) {
        Pauta pauta = pautaService.buscarEntidade(pautaId);
        Long reuniaoId = pauta.getReuniao().getId();

        List<PlanilhaService.LinhaVoto> linhas = planilhaService.lerVotos(arquivo);
        if (linhas.isEmpty()) {
            throw new RegraNegocioException("A planilha de votos enviada esta vazia.");
        }

        Set<String> comVotoManual = new LinkedHashSet<>();
        for (VotoImportado existente : votoImportadoRepository.findByPautaIdOrderByIdAsc(pautaId)) {
            if (existente.getOrigem() == OrigemVoto.MANUAL) {
                comVotoManual.add(existente.getEmailVotante().toLowerCase());
            }
        }

        // Reimportar a mesma pauta comeca do zero (so os votos de origem PLANILHA),
        // para nao acumular linhas duplicadas.
        votoImportadoRepository.deleteByPautaIdAndOrigem(pautaId, OrigemVoto.PLANILHA);

        for (PlanilhaService.LinhaVoto linha : linhas) {
            if (comVotoManual.contains(linha.email())) {
                continue; // ja tem voto manual cadastrado para este e-mail - a planilha nao sobrescreve
            }
            // Registra a presenca (e tenta casar com uma linha de presenca por nome ja
            // existente - ver PresencaGeralService) ANTES de calcular o status do voto:
            // se essa pessoa ja tinha sido validada/negada enquanto so constava por nome
            // na presenca, a decisao ja migrada entra no calculo do status logo abaixo.
            presencaGeralService.registrarParticipanteApartirDeVoto(pauta.getReuniao(), linha.email(), linha.nome());

            VotoImportado voto = new VotoImportado();
            voto.setPauta(pauta);
            voto.setEmailVotante(linha.email());
            voto.setVoto(linha.voto());
            voto.setOrigem(OrigemVoto.PLANILHA);
            voto.setStatus(calcularStatusAtual(reuniaoId, pautaId, linha.email()));
            votoImportadoRepository.save(voto);
        }

        presencaGeralService.registrarSnapshotParaPauta(pautaId);
        return montarResposta(pautaId);
    }

    /**
     * Cadastra (ou atualiza, se já existir) o voto manual de alguém que não
     * veio na planilha - ex.: uma pessoa que votou escrevendo no chat da
     * reunião. Aceita e-mail (quando a secretaria souber) ou só o nome; sem
     * e-mail, o nome (normalizado) vira o identificador dessa pessoa, igual
     * já acontece na lista de presença sem e-mail.
     */
    @Transactional
    public List<VotoResultadoDTO> registrarVotoManual(Long pautaId, VotoManualRequestDTO dto) {
        Pauta pauta = pautaService.buscarEntidade(pautaId);
        Long reuniaoId = pauta.getReuniao().getId();

        String identificador = resolverIdentificador(dto.getEmail(), dto.getNome());
        if (identificador.isBlank()) {
            throw new RegraNegocioException("Informe o e-mail ou o nome da pessoa que votou.");
        }
        if (dto.getVoto() == null || dto.getVoto().isBlank()) {
            throw new RegraNegocioException("Informe o voto.");
        }

        // Mesma ordem de registrarVotos: presenca primeiro (tenta casar com uma linha
        // por nome ja existente quando a secretaria informou e-mail e nome), status depois.
        presencaGeralService.registrarParticipanteApartirDeVoto(pauta.getReuniao(), identificador, dto.getNome());

        // Cadastrar o voto na mao e' a propria secretaria vouching por essa pessoa - nao faz
        // sentido pedir uma segunda confirmacao via pop-up depois. So cria a decisao se o
        // identificador ainda nao esta na lista de conselheiros cadastrada (senao ja e' valido
        // sem precisar de decisao manual, e upsertDecisao geraria uma linha desnecessaria).
        if (!reconhecimentoVotanteService.estaNaListaDeVotantes(reuniaoId, identificador)) {
            upsertDecisao(reuniaoId, null, identificador, EscopoDecisao.REUNIAO, TipoDecisao.VALIDAR, pauta);
        }

        // Se já existe QUALQUER voto (da planilha ou manual) deste identificador nesta pauta,
        // atualiza em vez de criar uma linha nova - senão a pessoa ficaria contada duas vezes
        // (uma linha da planilha e outra manual) no resultado/resumo.
        List<VotoImportado> existentes = votoImportadoRepository
            .findByPautaIdAndEmailVotanteIgnoreCase(pautaId, identificador);
        VotoImportado voto = existentes.isEmpty() ? new VotoImportado() : existentes.get(0);
        voto.setPauta(pauta);
        voto.setEmailVotante(identificador);
        voto.setVoto(dto.getVoto().trim());
        voto.setOrigem(OrigemVoto.MANUAL);
        voto.setStatus(calcularStatusAtual(reuniaoId, pautaId, identificador));
        votoImportadoRepository.save(voto);

        presencaGeralService.registrarSnapshotParaPauta(pautaId);

        return listarResultado(pautaId);
    }

    public List<VotoResultadoDTO> listarResultado(Long pautaId) {
        return votoImportadoRepository.findByPautaIdOrderByIdAsc(pautaId).stream()
            .map(v -> VotoResultadoDTO.de(v, v.getStatus() != StatusValidacao.RECONHECIDO))
            .toList();
    }

    /**
     * Registra a decisao manual da secretaria (validar/negar) para um e-mail,
     * no escopo indicado (so esta pauta, ou toda a reuniao). Tambem serve para
     * REVISAR uma decisao ja tomada anteriormente (a secretaria pode reabrir o
     * pop-up de validacao a qualquer momento e trocar validar/negar, ou trocar
     * o escopo) - por isso, ao registrar, qualquer decisao antiga desse e-mail
     * no escopo OPOSTO e' removida (senao ela ficaria "esquecida" no banco e,
     * no caso de uma REUNIAO antiga esquecida, continuaria vencendo sobre uma
     * PAUTA nova, ja que REUNIAO tem precedencia no calculo do status).
     *
     * Recalcula o status de TODOS os votos ja importados desse e-mail em
     * QUALQUER pauta da reuniao - nao so na pauta atual - para garantir
     * consistencia mesmo quando a revisao acontece numa pauta diferente da que
     * gerou o alerta original. Tambem e' usado pela lista de presenca (o
     * identificador pode ser um e-mail ou um nome) - as duas telas
     * compartilham a mesma fila de decisoes.
     */
    @Transactional
    public List<VotoResultadoDTO> registrarDecisao(Long pautaId, DecisaoRequestDTO dto) {
        Pauta pauta = pautaService.buscarEntidade(pautaId);
        Long reuniaoId = pauta.getReuniao().getId();
        String identificador = normalizarIdentificador(dto.getEmail());

        if (reconhecimentoVotanteService.estaNaListaDeVotantes(reuniaoId, identificador)) {
            throw new RegraNegocioException(
                "Este identificador ja consta na lista de conselheiros cadastrada - nao ha necessidade de decisao manual.");
        }

        if (dto.getEscopo() == EscopoDecisao.REUNIAO) {
            upsertDecisao(reuniaoId, null, identificador, EscopoDecisao.REUNIAO, dto.getDecisao(), pauta);
            decisaoManualRepository.deleteByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(
                reuniaoId, identificador, EscopoDecisao.PAUTA);
        } else {
            upsertDecisao(reuniaoId, pautaId, identificador, EscopoDecisao.PAUTA, dto.getDecisao(), pauta);
            decisaoManualRepository.deleteByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(
                reuniaoId, identificador, EscopoDecisao.REUNIAO);
        }

        for (VotoImportado voto : votoImportadoRepository.findByPauta_Reuniao_IdAndEmailVotanteIgnoreCase(reuniaoId, identificador)) {
            voto.setStatus(calcularStatusAtual(reuniaoId, voto.getPauta().getId(), identificador));
            votoImportadoRepository.save(voto);
        }

        // A decisao pode ter mudado quem conta como "apto" na presenca desta pauta
        // (escopo PAUTA) ou de todas as pautas da reuniao (escopo REUNIAO).
        if (dto.getEscopo() == EscopoDecisao.REUNIAO) {
            presencaGeralService.atualizarHistoricoDeTodasAsPautas(reuniaoId);
        } else {
            presencaGeralService.registrarSnapshotParaPauta(pautaId);
        }

        return listarResultado(pautaId);
    }

    public byte[] exportarValidadosCsv(Long pautaId) {
        return planilhaService.exportarVotosValidadosCsv(listarResultado(pautaId));
    }

    /**
     * "Lista de votação" desta pauta: dentre os conselheiros aptos a votar
     * aqui (cadastrados, ou validados via pop-up de presença/votos), o voto
     * de cada um, ou "não votou" - cruza a lista de aptos com os votos já
     * importados desta pauta. Ver Javadoc de
     * {@link PresencaGeralService#listarVotacaoPorPauta}.
     */
    public List<LinhaVotacaoDTO> listarVotacao(Long pautaId) {
        return presencaGeralService.listarVotacaoPorPauta(pautaId);
    }

    /**
     * Mesma decisão manual de {@link #registrarDecisao}, mas tomada a partir
     * da checagem de presença GERAL da reunião ({@link PresencaGeralService}),
     * que não está presa a nenhuma pauta. Por isso o escopo aqui só pode ser
     * REUNIAO (não existe uma pauta específica para restringir a decisão) -
     * o valor de {@code dto.getEscopo()} é ignorado.
     *
     * Assim como em {@link #registrarDecisao}, recalcula o status de todos os
     * votos já importados desse identificador em qualquer pauta da reunião,
     * para manter consistência com decisões tomadas por aqui.
     */
    @Transactional
    public void registrarDecisaoGeral(Long reuniaoId, DecisaoRequestDTO dto) {
        Reuniao reuniao = reuniaoRepository.findById(reuniaoId)
            .orElseThrow(() -> new RegraNegocioException("Reunião não encontrada."));
        String identificador = normalizarIdentificador(dto.getEmail());

        if (reconhecimentoVotanteService.estaNaListaDeVotantes(reuniaoId, identificador)) {
            throw new RegraNegocioException(
                "Este identificador ja consta na lista de conselheiros cadastrada - nao ha necessidade de decisao manual.");
        }

        DecisaoManual existente = decisaoManualRepository
            .findByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(reuniaoId, identificador, EscopoDecisao.REUNIAO)
            .orElse(null);
        DecisaoManual alvo = existente != null ? existente : new DecisaoManual();
        alvo.setEmailVotante(identificador);
        alvo.setReuniao(reuniao);
        alvo.setPauta(null);
        alvo.setEscopo(EscopoDecisao.REUNIAO);
        alvo.setDecisao(dto.getDecisao());
        alvo.setDataHora(java.time.LocalDateTime.now());
        decisaoManualRepository.save(alvo);

        decisaoManualRepository.deleteByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(
            reuniaoId, identificador, EscopoDecisao.PAUTA);

        for (VotoImportado voto : votoImportadoRepository.findByPauta_Reuniao_IdAndEmailVotanteIgnoreCase(reuniaoId, identificador)) {
            voto.setStatus(calcularStatusAtual(reuniaoId, voto.getPauta().getId(), identificador));
            votoImportadoRepository.save(voto);
        }

        presencaGeralService.atualizarHistoricoDeTodasAsPautas(reuniaoId);
    }

    // ---------------------------------------------------------------------

    private String resolverIdentificador(String email, String nome) {
        if (email != null && !email.isBlank()) {
            return email.trim().toLowerCase();
        }
        if (nome != null && !nome.isBlank()) {
            return NormalizadorTexto.normalizar(nome);
        }
        return "";
    }

    /**
     * O pop-up de validação sempre manda o valor no campo "email" do DTO,
     * mesmo quando é, na verdade, um nome (participante de presença sem
     * e-mail) - já chega normalizado (e-mail em minúsculas ou nome já
     * normalizado) na maioria dos casos, mas normaliza de novo aqui por
     * segurança (a operação é idempotente).
     */
    private String normalizarIdentificador(String valorBruto) {
        if (valorBruto == null) {
            return "";
        }
        String valor = valorBruto.trim();
        if (valor.isBlank()) {
            return "";
        }
        return valor.contains("@") ? valor.toLowerCase() : NormalizadorTexto.normalizar(valor);
    }

    private void upsertDecisao(Long reuniaoId, Long pautaIdOuNulo, String identificador,
                                EscopoDecisao escopo, TipoDecisao decisao, Pauta pauta) {

        DecisaoManual existente = escopo == EscopoDecisao.REUNIAO
            ? decisaoManualRepository.findByReuniaoIdAndEmailVotanteIgnoreCaseAndEscopo(reuniaoId, identificador, escopo).orElse(null)
            : decisaoManualRepository.findByPautaIdAndEmailVotanteIgnoreCaseAndEscopo(pautaIdOuNulo, identificador, escopo).orElse(null);

        DecisaoManual alvo = existente != null ? existente : new DecisaoManual();
        alvo.setEmailVotante(identificador);
        alvo.setReuniao(pauta.getReuniao());
        alvo.setPauta(escopo == EscopoDecisao.PAUTA ? pauta : null);
        alvo.setEscopo(escopo);
        alvo.setDecisao(decisao);
        alvo.setDataHora(java.time.LocalDateTime.now());

        decisaoManualRepository.save(alvo);
    }

    /**
     * Calcula o status atual de um identificador (e-mail ou nome) para uma
     * pauta/reuniao. Delega para {@link ReconhecimentoVotanteService#calcularStatus},
     * que e' a mesma regra (e as mesmas decisoes manuais) usada pela lista de
     * presenca - ver {@link CalculadoraStatusVoto}.
     */
    private StatusValidacao calcularStatusAtual(Long reuniaoId, Long pautaId, String identificador) {
        return reconhecimentoVotanteService.calcularStatus(reuniaoId, pautaId, identificador);
    }

    private ImportarVotosResponseDTO montarResposta(Long pautaId) {
        List<VotoResultadoDTO> resultado = listarResultado(pautaId);

        Set<String> pendencias = new LinkedHashSet<>();
        for (VotoResultadoDTO voto : resultado) {
            if (voto.getStatus() == StatusValidacao.PENDENTE) {
                pendencias.add(voto.getEmail());
            }
        }

        return new ImportarVotosResponseDTO(resultado, List.copyOf(pendencias));
    }
}
