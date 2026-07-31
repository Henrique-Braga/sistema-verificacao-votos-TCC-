package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.core.NormalizadorTexto;
import br.ufu.conselhos.votos.dto.ConselheiroAptoDTO;
import br.ufu.conselhos.votos.dto.LinhaVotacaoDTO;
import br.ufu.conselhos.votos.dto.ParticipantePresencaDTO;
import br.ufu.conselhos.votos.dto.PresencaGeralResponseDTO;
import br.ufu.conselhos.votos.dto.RegistroPresencaDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import br.ufu.conselhos.votos.model.DecisaoManual;
import br.ufu.conselhos.votos.model.Pauta;
import br.ufu.conselhos.votos.model.ParticipanteReuniao;
import br.ufu.conselhos.votos.model.RegistroPresenca;
import br.ufu.conselhos.votos.model.Reuniao;
import br.ufu.conselhos.votos.model.Votante;
import br.ufu.conselhos.votos.model.VotoImportado;
import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.OrigemParticipante;
import br.ufu.conselhos.votos.model.enums.StatusConselheiroApto;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;
import br.ufu.conselhos.votos.repository.DecisaoManualRepository;
import br.ufu.conselhos.votos.repository.ParticipanteReuniaoRepository;
import br.ufu.conselhos.votos.repository.RegistroPresencaRepository;
import br.ufu.conselhos.votos.repository.ReuniaoRepository;
import br.ufu.conselhos.votos.repository.VotanteRepository;
import br.ufu.conselhos.votos.repository.VotoImportadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Presença da reunião: UMA lista só ({@link ParticipanteReuniao}), não presa
 * a nenhuma pauta específica. Existe para a secretaria poder conferir quem
 * está presente a qualquer momento da reunião — por exemplo, logo no início,
 * antes de a primeira pauta sequer ser cadastrada ou votada.
 *
 * <p>Cada importação de planilha ({@link #importar}) é ADITIVA: quem já
 * estava na lista nunca é removido por causa de uma importação nova, mesmo
 * que não apareça mais no arquivo mais recente - uma vez que uma pessoa
 * (conselheira ou não) apareceu na reunião, ainda que por um breve momento,
 * sua presença fica registrada para a reunião inteira. Quem é novo no
 * arquivo é adicionado; quem já estava, permanece.
 *
 * <p>Separado disso, cada linha do arquivo (quando é um relatório do Teams
 * com a coluna "Atividade"/"Activity") também informa se aquela pessoa está
 * ONLINE NESTE EXATO MOMENTO (última ocorrência dela no arquivo não é
 * "Saiu"/"Left") - ver {@link PlanilhaService.ParticipanteImportado}. Esse
 * dado não é persistido linha a linha; ele só é usado para devolver, na
 * resposta desta importação específica, quantas pessoas estão online agora e
 * quantas delas são conselheiros (pop-up de quórum da secretaria) - ver
 * {@link #importar}.
 *
 * <p>Essa lista foi, numa versão anterior, duplicada por pauta (uma lista de
 * identidades por pauta, além da lista da reunião). Isso permitia responder
 * "quem estava presente quando a pauta X foi votada" com precisão de
 * identidade, mas exigia subir a mesma planilha várias vezes e duplicava a
 * lógica de deduplicação/canonicalização. Foi simplificado para UMA lista de
 * identidades por reunião; o que cada pauta guarda é só um RETRATO NUMÉRICO
 * daquele momento ({@link RegistroPresenca}: quantos participantes e quantos
 * conselheiros online), recalculado a partir desta lista sempre que algo
 * relevante acontece para aquela pauta (voto importado/cadastrado, decisão da
 * secretaria, ou mudança na própria lista de presença) - ver
 * {@link #registrarSnapshotParaPauta} e {@link #atualizarHistoricoDeTodasAsPautas}.
 *
 * <p>Uma decisão manual (validar/negar) tomada a partir do pop-up de
 * validação desta lista só pode valer para a REUNIÃO inteira (não há uma
 * pauta específica para restringir a decisão) — ver
 * {@link CruzamentoVotosService#registrarDecisaoGeral} e
 * {@link ReconhecimentoVotanteService#calcularStatus}, chamado aqui sempre
 * com pautaId nulo (o que faz a consulta de decisão por pauta simplesmente
 * não encontrar nada, sem lançar erro).
 */
@Service
public class PresencaGeralService {

    private final ReuniaoRepository reuniaoRepository;
    private final PlanilhaService planilhaService;
    private final ParticipanteReuniaoRepository participanteReuniaoRepository;
    private final ReconhecimentoVotanteService reconhecimentoVotanteService;
    private final PautaService pautaService;
    private final RegistroPresencaRepository registroPresencaRepository;
    private final DecisaoManualRepository decisaoManualRepository;
    private final VotoImportadoRepository votoImportadoRepository;
    private final VotanteRepository votanteRepository;

    public PresencaGeralService(ReuniaoRepository reuniaoRepository,
                                 PlanilhaService planilhaService,
                                 ParticipanteReuniaoRepository participanteReuniaoRepository,
                                 ReconhecimentoVotanteService reconhecimentoVotanteService,
                                 PautaService pautaService,
                                 RegistroPresencaRepository registroPresencaRepository,
                                 DecisaoManualRepository decisaoManualRepository,
                                 VotoImportadoRepository votoImportadoRepository,
                                 VotanteRepository votanteRepository) {
        this.reuniaoRepository = reuniaoRepository;
        this.planilhaService = planilhaService;
        this.participanteReuniaoRepository = participanteReuniaoRepository;
        this.reconhecimentoVotanteService = reconhecimentoVotanteService;
        this.pautaService = pautaService;
        this.registroPresencaRepository = registroPresencaRepository;
        this.decisaoManualRepository = decisaoManualRepository;
        this.votoImportadoRepository = votoImportadoRepository;
        this.votanteRepository = votanteRepository;
    }

    /**
     * Importa a planilha/relatório de presença e ADICIONA à lista viva da
     * reunião quem ainda não estava lá - nunca remove ninguém: uma vez que
     * uma pessoa apareceu na reunião (mesmo que por um breve momento), ela
     * fica registrada como presente para a reunião inteira, mesmo que uma
     * importação futura não a traga mais.
     *
     * <p>Uma linha que já foi "promovida" para e-mail (ver
     * {@link #promoverParaEmail}, porque a pessoa votou depois de aparecer só
     * por nome numa presença anterior) continua sendo reconhecida como a
     * MESMA pessoa mesmo que esta planilha nova só traga o nome dela (típico
     * relatório do Teams, sem e-mail) - a comparação usa tanto o
     * identificador quanto o nome de exibição já cadastrado, então essa linha
     * não é duplicada (o que perderia o vínculo com a decisão/voto já
     * registrados e reabriria o pop-up de validação à toa).
     *
     * <p>Além de atualizar a lista, calcula quantas pessoas estão ONLINE AGORA
     * e quantas dessas são conselheiros - ver
     * {@link PlanilhaService.ParticipanteImportado} e
     * {@link PresencaGeralResponseDTO#getOnlineAgora()}. Esses dois números são
     * lidos da MESMA lista de participantes já montada por {@link #montarResposta}
     * (não de um contador à parte calculado durante a importação), pra garantir
     * que o pop-up de quórum nunca mostre um número diferente do que a tabela de
     * presença exibe logo em seguida. Por decisão de produto, "conselheiro" aqui
     * só conta quem JÁ está validado (cadastrado como conselheiro, ou com decisão
     * manual já tomada) - alguém novo, ainda pendente, não entra nessa contagem
     * até a secretaria validar (o que acontece naturalmente, já que
     * {@link ReconhecimentoVotanteService#calcularStatus} devolve PENDENTE pra
     * quem não tem decisão nenhuma ainda).
     */
    @Transactional
    public PresencaGeralResponseDTO importar(Long reuniaoId, MultipartFile arquivo) {
        Reuniao reuniao = buscarEntidade(reuniaoId);
        List<PlanilhaService.ParticipanteImportado> participantesArquivo =
            planilhaService.lerParticipantesPresenca(arquivo);

        List<ParticipanteReuniao> existentes = participanteReuniaoRepository
            .findByReuniaoIdOrderByNomeExibicaoAsc(reuniaoId);
        mesclarDuplicatas(reuniaoId, existentes);

        Map<String, ParticipanteReuniao> existentePorIdentificador = new HashMap<>();
        Map<String, ParticipanteReuniao> existentePorNome = new HashMap<>();
        for (ParticipanteReuniao participante : existentes) {
            existentePorIdentificador.put(participante.getIdentificador().toLowerCase(), participante);
            existentePorNome.put(NormalizadorTexto.normalizar(participante.getNomeExibicao()), participante);
        }

        for (PlanilhaService.ParticipanteImportado item : participantesArquivo) {
            String identificadorBruto = item.identificador();
            String canonico = identificadorCanonico(reuniaoId, identificadorBruto);
            String normalizado = normalizar(identificadorBruto);

            ParticipanteReuniao entidade = canonico.isBlank() ? null : existentePorIdentificador.get(canonico.toLowerCase());
            if (entidade == null && !normalizado.contains("@")) {
                entidade = existentePorNome.get(normalizado);
            }

            if (entidade == null) {
                // Nova pessoa (ou primeira vez que aparece nesta reunião) - entra na lista.
                entidade = adicionarSeNovo(reuniao, identificadorBruto, identificadorBruto, OrigemParticipante.PLANILHA);
                if (entidade != null) {
                    // Registra no mapa em memória também - cobre o caso (raro) de o mesmo
                    // identificador/nome aparecer mais de uma vez nesta mesma importação.
                    existentePorIdentificador.put(entidade.getIdentificador().toLowerCase(), entidade);
                    existentePorNome.putIfAbsent(NormalizadorTexto.normalizar(entidade.getNomeExibicao()), entidade);
                }
            }

            if (entidade != null) {
                // Atualiza o status "online agora" desta pessoa - só quem aparece neste
                // arquivo é tocado; quem não é mencionado mantém o último valor conhecido.
                entidade.setOnline(item.online());
                participanteReuniaoRepository.save(entidade);
            }
        }

        atualizarHistoricoDeTodasAsPautas(reuniao);
        PresencaGeralResponseDTO resposta = montarResposta(reuniao);

        // "onlineAgora"/"conselheirosOnlineAgora" (números do pop-up de quórum) são calculados
        // a partir da MESMA lista de participantes que a resposta acima já monta - e não com um
        // contador separado dentro do loop de importação acima - pra garantir que o pop-up NUNCA
        // divirja do que a tabela de presença mostra logo em seguida. Antes cada um resolvia o
        // identificador de um jeito ligeiramente diferente e podiam sair números diferentes (o
        // pop-up chegou a mostrar menos conselheiros aptos do que a tabela realmente tinha).
        int onlineAgora = 0;
        int conselheirosOnlineAgora = 0;
        for (ParticipantePresencaDTO participante : resposta.getParticipantes()) {
            if (Boolean.TRUE.equals(participante.getOnline())) {
                onlineAgora++;
                if (participante.isApto()) {
                    conselheirosOnlineAgora++;
                }
            }
        }
        resposta.setOnlineAgora(onlineAgora);
        resposta.setConselheirosOnlineAgora(conselheirosOnlineAgora);
        return resposta;
    }

    /** Adiciona manualmente um participante à lista de presença da reunião. */
    @Transactional
    public PresencaGeralResponseDTO adicionarManual(Long reuniaoId, String identificadorBruto) {
        if (identificadorBruto == null || identificadorBruto.isBlank()) {
            throw new RegraNegocioException("Informe o e-mail ou o nome do participante.");
        }
        Reuniao reuniao = buscarEntidade(reuniaoId);
        adicionarSeNovo(reuniao, identificadorBruto, identificadorBruto, OrigemParticipante.MANUAL);
        atualizarHistoricoDeTodasAsPautas(reuniao);
        return montarResposta(reuniao);
    }

    /** Remove um participante da lista de presença da reunião (não afeta votos já registrados dele). */
    @Transactional
    public PresencaGeralResponseDTO remover(Long reuniaoId, Long participanteId) {
        Reuniao reuniao = buscarEntidade(reuniaoId);
        ParticipanteReuniao participante = participanteReuniaoRepository.findById(participanteId)
            .orElseThrow(() -> new RegraNegocioException("Participante não encontrado."));
        if (!participante.getReuniao().getId().equals(reuniaoId)) {
            throw new RegraNegocioException("Este participante não pertence a esta reunião.");
        }
        participanteReuniaoRepository.delete(participante);
        atualizarHistoricoDeTodasAsPautas(reuniao);
        return montarResposta(reuniao);
    }

    public PresencaGeralResponseDTO buscarAtual(Long reuniaoId) {
        return montarResposta(buscarEntidade(reuniaoId));
    }

    /**
     * Chamado pelo cruzamento de votos: garante que quem votou também conste
     * na lista de presença da reunião, mesmo que não tenha aparecido (ou
     * ainda não tenha sido importada) nenhuma planilha de presença.
     *
     * <p>"nomeDoVoto" vem da coluna "Name" da exportação real do Forms/Teams
     * (vazio no formato simplificado de duas colunas, ou num voto manual sem
     * nome informado). Quando presente, é usado para tentar casar este voto
     * com uma linha de presença já existente identificada só por NOME (o
     * relatório de presença do Teams não traz e-mail) - sem isso, alguém que
     * NÃO é conselheiro cadastrado (a canonicalização por conselheiros não
     * ajuda nesse caso) ficaria com duas linhas na lista: uma pelo nome
     * (presença) e outra pelo e-mail (voto). Ver {@link #promoverParaEmail}.
     *
     * <p><b>Importante:</b> quando NENHUMA linha por nome é encontrada pra
     * promover (ex.: o voto chegou antes de qualquer planilha de presença),
     * a nova linha criada por e-mail usa "nomeDoVoto" como nome de exibição
     * (não o e-mail!) - sem isso, uma importação de presença FUTURA (que só
     * traz o nome, sem e-mail) não teria como reconhecer que já existe uma
     * linha para essa pessoa (a busca por nome compara contra o nome de
     * exibição - ver {@link #importar}), e acabaria criando uma SEGUNDA linha
     * pra mesma pessoa, agora por nome. Se a linha por e-mail já existir mas
     * ainda não tiver um nome de exibição conhecido (foi criada antes de
     * sabermos o nome dela), este método também aproveita pra preencher esse
     * nome agora, "curando" o dado pra próximas importações de presença.
     *
     * <p>Também marca a pessoa como <b>online</b> (ver {@link #marcarOnlinePorVoto}) - quem
     * vota obviamente está presente naquele momento, mesmo que a última planilha de presença
     * importada diga "offline" (ela pode ter sido importada antes de a pessoa sair e voltar
     * à reunião, e nenhuma planilha nova foi carregada ainda pra atualizar isso).
     */
    @Transactional
    public void registrarParticipanteApartirDeVoto(Reuniao reuniao, String identificador, String nomeDoVoto) {
        String email = normalizar(identificador);
        String nomeConhecido = nomeDoVoto != null && !nomeDoVoto.isBlank() ? nomeDoVoto.trim() : null;

        if (!email.isBlank() && email.contains("@") && nomeConhecido != null) {
            String nomeNormalizado = NormalizadorTexto.normalizar(nomeConhecido);
            ParticipanteReuniao existentePorNome = buscarUnicoPorIdentificador(reuniao.getId(), nomeNormalizado);
            if (existentePorNome != null) {
                promoverParaEmail(existentePorNome, email);
                return;
            }
        }

        ParticipanteReuniao existentePorEmail = email.isBlank() ? null : buscarUnicoPorIdentificador(reuniao.getId(), email);
        if (existentePorEmail != null) {
            // Ja consta na lista - se o nome de exibicao dela ainda e' so o proprio
            // identificador (nome desconhecido ate agora) e este voto trouxe um nome,
            // aproveita pra corrigir, evitando que uma presenca futura duplique a linha.
            if (nomeConhecido != null && existentePorEmail.getNomeExibicao().equalsIgnoreCase(existentePorEmail.getIdentificador())) {
                existentePorEmail.setNomeExibicao(nomeConhecido);
            }
            marcarOnlinePorVoto(existentePorEmail);
            return;
        }

        // Linha nova criada por voto ja' nasce com online=TRUE (ver o valor padrao do campo em
        // ParticipanteReuniao) - nao precisa de uma chamada extra a marcarOnlinePorVoto aqui.
        adicionarSeNovo(reuniao, identificador, nomeConhecido != null ? nomeConhecido : identificador, OrigemParticipante.VOTO);
    }

    /**
     * Quem vota está, por definição, presente NESTE MOMENTO - mesmo que a última planilha de
     * presença importada não tenha percebido isso (ex.: a pessoa saiu da reunião e voltou depois
     * dessa importação, e nenhuma planilha nova foi carregada ainda para atualizar o status dela).
     * Chamado sempre que um voto é processado (planilha ou manual), para o badge "Online/Offline"
     * da lista de presença não ficar desatualizado em relação a quem sabidamente está votando.
     */
    private void marcarOnlinePorVoto(ParticipanteReuniao participante) {
        participante.setOnline(Boolean.TRUE);
        participanteReuniaoRepository.save(participante);
    }

    /**
     * Faz uma linha de presença hoje identificada por NOME (veio de um
     * relatório de presença do Teams sem e-mail, e não é conselheiro
     * cadastrado - senão a canonicalização já teria resolvido isso na
     * importação) passar a ser identificada pelo E-MAIL de quem votou, em
     * vez de criar uma segunda linha para a mesma pessoa. O nome de exibição
     * já cadastrado (geralmente melhor que o e-mail cru) é preservado.
     *
     * <p>Qualquer decisão manual (validar/negar) e voto já registrados sob o
     * identificador antigo (nome) são migrados para o e-mail, para que uma
     * decisão tomada enquanto a pessoa só constava por nome continue valendo
     * depois que ela é reconhecida por e-mail.
     */
    private void promoverParaEmail(ParticipanteReuniao participante, String email) {
        String identificadorAntigo = participante.getIdentificador();
        if (identificadorAntigo.equalsIgnoreCase(email)) {
            marcarOnlinePorVoto(participante);
            return;
        }
        Long reuniaoId = participante.getReuniao().getId();
        ParticipanteReuniao existentePorEmail = buscarUnicoPorIdentificador(reuniaoId, email);
        if (existentePorEmail != null) {
            // Já existe uma linha por e-mail (raro, mas possível) - mantém essa e descarta
            // a linha por nome, aproveitando o nome de exibição se a do e-mail não tiver um.
            if (existentePorEmail.getNomeExibicao().equalsIgnoreCase(existentePorEmail.getIdentificador())) {
                existentePorEmail.setNomeExibicao(participante.getNomeExibicao());
            }
            marcarOnlinePorVoto(existentePorEmail);
            migrarDecisoesEVotos(reuniaoId, identificadorAntigo, email);
            participanteReuniaoRepository.delete(participante);
            return;
        }
        participante.setIdentificador(email);
        marcarOnlinePorVoto(participante);
        migrarDecisoesEVotos(reuniaoId, identificadorAntigo, email);
    }

    /**
     * Busca a linha de um identificador dentro da reunião, tolerando (e
     * consertando) duplicatas antigas que porventura existam no banco.
     *
     * <p>A entidade {@link ParticipanteReuniao} tem uma constraint de
     * unicidade em (reuniao_id, identificador), mas ela é sensível a
     * maiúsculas/minúsculas no banco (H2/JPA comparam a constraint pelo texto
     * exato) - já a busca aqui é "IgnoreCase", de propósito, porque
     * identificador é sempre gravado já normalizado, mas dado de antes dessa
     * garantia existir de forma consistente pode ter ficado com variação de
     * caixa. Sem esse tratamento, {@code findAllByReuniaoIdAndIdentificadorIgnoreCase}
     * encontrando 2+ linhas faria o chamador explodir (era esse o efeito de
     * usar um {@code Optional}/resultado único direto: "Query did not return
     * a unique result"). Aqui, se houver mais de uma linha, elas são
     * mescladas na mais antiga (decisões/votos das outras são migrados pra
     * ela, e as duplicatas são removidas) — auto-corrige o dado ao ser usado,
     * em vez de exigir uma limpeza manual no banco.
     */
    private ParticipanteReuniao buscarUnicoPorIdentificador(Long reuniaoId, String identificador) {
        List<ParticipanteReuniao> encontrados = participanteReuniaoRepository
            .findAllByReuniaoIdAndIdentificadorIgnoreCase(reuniaoId, identificador);
        if (encontrados.isEmpty()) {
            return null;
        }
        if (encontrados.size() == 1) {
            return encontrados.get(0);
        }
        encontrados.sort(Comparator.comparing(ParticipanteReuniao::getDataRegistro));
        ParticipanteReuniao sobrevivente = encontrados.get(0);
        for (int i = 1; i < encontrados.size(); i++) {
            ParticipanteReuniao duplicado = encontrados.get(i);
            if (!duplicado.getIdentificador().equals(sobrevivente.getIdentificador())) {
                migrarDecisoesEVotos(reuniaoId, duplicado.getIdentificador(), sobrevivente.getIdentificador());
            }
            participanteReuniaoRepository.delete(duplicado);
        }
        return sobrevivente;
    }

    /**
     * Varre a lista de presença inteira da reunião e mescla qualquer grupo de
     * linhas com o mesmo identificador (ignorando maiúsculas/minúsculas) numa
     * só - dado sujo que pode ter ficado de antes das verificações de
     * duplicidade desta versão existirem. Chamado no início de {@link #importar},
     * assim qualquer duplicata antiga é corrigida sozinha na próxima vez que a
     * secretaria importar uma planilha de presença, sem precisar mexer no
     * banco na mão. A lista passada é atualizada em memória (duplicatas
     * removidas), para refletir o estado já corrigido pro resto do método.
     */
    private void mesclarDuplicatas(Long reuniaoId, List<ParticipanteReuniao> participantes) {
        Map<String, List<ParticipanteReuniao>> porIdentificador = new LinkedHashMap<>();
        for (ParticipanteReuniao participante : participantes) {
            porIdentificador
                .computeIfAbsent(participante.getIdentificador().toLowerCase(), k -> new ArrayList<>())
                .add(participante);
        }
        for (List<ParticipanteReuniao> grupo : porIdentificador.values()) {
            if (grupo.size() < 2) {
                continue;
            }
            grupo.sort(Comparator.comparing(ParticipanteReuniao::getDataRegistro));
            ParticipanteReuniao sobrevivente = grupo.get(0);
            for (int i = 1; i < grupo.size(); i++) {
                ParticipanteReuniao duplicado = grupo.get(i);
                if (!duplicado.getIdentificador().equals(sobrevivente.getIdentificador())) {
                    migrarDecisoesEVotos(reuniaoId, duplicado.getIdentificador(), sobrevivente.getIdentificador());
                }
                participanteReuniaoRepository.delete(duplicado);
                participantes.remove(duplicado);
            }
        }
    }

    /** Move decisões manuais e votos já registrados de um identificador antigo (nome) para o novo (e-mail) - ver {@link #promoverParaEmail}. */
    private void migrarDecisoesEVotos(Long reuniaoId, String identificadorAntigo, String novoIdentificador) {
        for (DecisaoManual decisao : decisaoManualRepository.findByReuniaoIdAndEmailVotanteIgnoreCase(reuniaoId, identificadorAntigo)) {
            decisao.setEmailVotante(novoIdentificador);
            decisaoManualRepository.save(decisao);
        }
        for (VotoImportado voto : votoImportadoRepository.findByPauta_Reuniao_IdAndEmailVotanteIgnoreCase(reuniaoId, identificadorAntigo)) {
            boolean jaExisteVotoPorEmail = votoImportadoRepository
                .existsByPautaIdAndEmailVotanteIgnoreCase(voto.getPauta().getId(), novoIdentificador);
            if (jaExisteVotoPorEmail) {
                votoImportadoRepository.delete(voto);
            } else {
                voto.setEmailVotante(novoIdentificador);
                votoImportadoRepository.save(voto);
            }
        }
    }

    /**
     * Recalcula e grava o retrato numérico ({@link RegistroPresenca}) de UMA
     * pauta específica, a partir do estado atual da lista de presença da
     * reunião: quantos participantes ela tem no total, e quantos desses são
     * conselheiros aptos a votar (considerando também decisões manuais no
     * escopo desta pauta especificamente).
     */
    @Transactional
    public void registrarSnapshotParaPauta(Long pautaId) {
        registrarSnapshotInterno(pautaService.buscarEntidade(pautaId));
    }

    /**
     * Mesma coisa que {@link #registrarSnapshotParaPauta}, mas para TODAS as
     * pautas já cadastradas da reunião de uma vez - usado sempre que algo que
     * afeta a reunião inteira muda (a própria lista de presença, ou uma
     * decisão manual em escopo REUNIAO).
     */
    @Transactional
    public void atualizarHistoricoDeTodasAsPautas(Long reuniaoId) {
        atualizarHistoricoDeTodasAsPautas(buscarEntidade(reuniaoId));
    }

    /** Histórico de retratos de presença (um por pauta) de toda a reunião, do mais recente pro mais antigo. */
    public List<RegistroPresencaDTO> listarHistoricoPorReuniao(Long reuniaoId) {
        return registroPresencaRepository.findByPauta_Reuniao_IdOrderByHorarioRegistroDesc(reuniaoId).stream()
            .map(RegistroPresencaDTO::de)
            .toList();
    }

    /**
     * "Lista de conselheiros aptos" desta reunião: a lista de conselheiros
     * cadastrada (Tela 1, sempre {@link StatusConselheiroApto#CADASTRADO}) +
     * qualquer pessoa que, especificamente NESTA reunião, foi validada ou
     * negada pela secretaria via pop-up (presença ou votos) sem ser
     * conselheiro cadastrado - existe pra secretaria acompanhar, ao longo da
     * reunião, quem passou a ter (ou perder) direito a voto por decisão
     * manual, além dos conselheiros já cadastrados de partida.
     *
     * <p>Por decisão de produto, esse incremento vale só para esta reunião -
     * NÃO grava nada na lista de conselheiros cadastrada (Tela 1); uma pessoa
     * validada aqui volta a depender de decisão manual em qualquer outra
     * reunião.
     *
     * <p>Uma decisão em escopo REUNIAO tem precedência sobre decisões em
     * escopo PAUTA para o mesmo identificador (mesma regra de
     * {@link ReconhecimentoVotanteService#calcularStatus}); entre decisões de
     * mesmo escopo, a mais recente vence. Quem já é conselheiro cadastrado
     * aparece sempre como CADASTRADO, mesmo que tenha sido negado numa pauta
     * específica (cadastro tem prioridade máxima - ver {@link br.ufu.conselhos.votos.core.CalculadoraStatusVoto}).
     */
    public List<ConselheiroAptoDTO> listarConselheirosAptos(Long reuniaoId) {
        buscarEntidade(reuniaoId);

        Map<String, String> nomeExibicaoPorIdentificador = new HashMap<>();
        for (ParticipanteReuniao participante : participanteReuniaoRepository
                .findByReuniaoIdOrderByNomeExibicaoAsc(reuniaoId)) {
            nomeExibicaoPorIdentificador.put(participante.getIdentificador().toLowerCase(), participante.getNomeExibicao());
        }

        Map<String, ConselheiroAptoDTO> resultado = new LinkedHashMap<>();
        for (Votante votante : votanteRepository.findByReuniaoIdAndAtivoTrue(reuniaoId)) {
            String chave = votante.getEmail().toLowerCase();
            resultado.put(chave, new ConselheiroAptoDTO(chave, votante.getNome(), StatusConselheiroApto.CADASTRADO));
        }

        List<DecisaoManual> decisoes = decisaoManualRepository.findByReuniaoIdOrderByDataHoraDesc(reuniaoId);
        Map<String, DecisaoManual> melhorDecisaoPorIdentificador = new LinkedHashMap<>();
        for (DecisaoManual decisao : decisoes) {
            if (decisao.getEscopo() == EscopoDecisao.REUNIAO) {
                melhorDecisaoPorIdentificador.putIfAbsent(decisao.getEmailVotante().toLowerCase(), decisao);
            }
        }
        for (DecisaoManual decisao : decisoes) {
            if (decisao.getEscopo() == EscopoDecisao.PAUTA) {
                melhorDecisaoPorIdentificador.putIfAbsent(decisao.getEmailVotante().toLowerCase(), decisao);
            }
        }

        for (DecisaoManual decisao : melhorDecisaoPorIdentificador.values()) {
            String chave = decisao.getEmailVotante().toLowerCase();
            if (resultado.containsKey(chave)) {
                continue; // ja e' conselheiro cadastrado - cadastro tem prioridade (ver Javadoc acima)
            }
            String nomeExibicao = nomeExibicaoPorIdentificador.getOrDefault(chave, decisao.getEmailVotante());
            StatusConselheiroApto status = decisao.getDecisao() == TipoDecisao.VALIDAR
                ? StatusConselheiroApto.VALIDADO
                : StatusConselheiroApto.NEGADO;
            resultado.put(chave, new ConselheiroAptoDTO(decisao.getEmailVotante(), nomeExibicao, status));
        }

        return resultado.values().stream()
            .sorted(Comparator.comparing(ConselheiroAptoDTO::getNomeExibicao, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    /** CSV (compatível com Excel) da "Lista de conselheiros aptos" desta reunião, para download. */
    public byte[] exportarConselheirosAptosCsv(Long reuniaoId) {
        return planilhaService.exportarConselheirosAptosCsv(listarConselheirosAptos(reuniaoId));
    }

    /**
     * "Lista de votação" de uma pauta específica: dentre todo mundo que já
     * apareceu nesta reunião (conselheiro cadastrado, presença ou voto em
     * qualquer pauta) e está APTO A VOTAR NESTA PAUTA especificamente
     * (considerando também decisões manuais em escopo PAUTA, via
     * {@link ReconhecimentoVotanteService#calcularStatus} com o pautaId
     * desta pauta), mostra o voto que essa pessoa registrou aqui - ou
     * {@code votou = false} se ela é apta mas não tem nenhum voto
     * registrado nesta pauta (esteve/está presente e apta, mas não votou).
     *
     * <p>Só entra na lista quem está apto - alguém pendente ou negado não
     * aparece aqui (a fila de pendências de {@link CruzamentoVotosService}
     * já cobre esse caso à parte).
     */
    public List<LinhaVotacaoDTO> listarVotacaoPorPauta(Long pautaId) {
        Pauta pauta = pautaService.buscarEntidade(pautaId);
        Long reuniaoId = pauta.getReuniao().getId();

        // Pool de candidatos: conselheiro cadastrado, ou qualquer identificador que já
        // apareceu nesta reunião (presença ou voto em qualquer pauta) - o filtro de quem
        // efetivamente é apto NESTA pauta acontece abaixo, via calcularStatus.
        Map<String, String> nomeExibicaoPorChave = new LinkedHashMap<>();
        Map<String, String> identificadorOriginalPorChave = new LinkedHashMap<>();
        for (Votante votante : votanteRepository.findByReuniaoIdAndAtivoTrue(reuniaoId)) {
            String chave = votante.getEmail().toLowerCase();
            nomeExibicaoPorChave.put(chave, votante.getNome());
            identificadorOriginalPorChave.put(chave, votante.getEmail().toLowerCase());
        }
        Map<String, Boolean> onlinePorChave = new HashMap<>();
        for (ParticipanteReuniao participante : participanteReuniaoRepository
                .findByReuniaoIdOrderByNomeExibicaoAsc(reuniaoId)) {
            String chave = participante.getIdentificador().toLowerCase();
            nomeExibicaoPorChave.putIfAbsent(chave, participante.getNomeExibicao());
            identificadorOriginalPorChave.putIfAbsent(chave, participante.getIdentificador());
            onlinePorChave.put(chave, participante.getOnline());
        }

        Map<String, VotoImportado> votoPorChave = new HashMap<>();
        for (VotoImportado voto : votoImportadoRepository.findByPautaIdOrderByIdAsc(pautaId)) {
            String chave = voto.getEmailVotante().toLowerCase();
            votoPorChave.put(chave, voto);
            // Cobre o caso raro de alguém que votou sem nunca ter entrado na presença
            // (não deveria acontecer, já que todo voto registra presença - ver
            // registrarParticipanteApartirDeVoto - mas evita perder a linha se acontecer).
            nomeExibicaoPorChave.putIfAbsent(chave, voto.getEmailVotante());
            identificadorOriginalPorChave.putIfAbsent(chave, voto.getEmailVotante());
        }

        List<LinhaVotacaoDTO> linhas = new ArrayList<>();
        for (Map.Entry<String, String> entry : nomeExibicaoPorChave.entrySet()) {
            String chave = entry.getKey();
            String identificador = identificadorOriginalPorChave.get(chave);
            StatusValidacao status = reconhecimentoVotanteService.calcularStatus(reuniaoId, pautaId, identificador);
            if (!status.isValido()) {
                continue; // so lista quem tem direito a voto NESTA pauta
            }
            VotoImportado voto = votoPorChave.get(chave);
            linhas.add(new LinhaVotacaoDTO(identificador, entry.getValue(), voto != null,
                voto != null ? voto.getVoto() : null, onlinePorChave.get(chave)));
        }

        // Prioriza quem esta ONLINE E NAO VOTOU no topo - e' o principal controle desta
        // lista (ver Javadoc da classe). Dentro de cada grupo, ordena por nome.
        return linhas.stream()
            .sorted(Comparator
                .comparing((LinhaVotacaoDTO l) -> !(Boolean.TRUE.equals(l.getOnline()) && !l.isVotou()))
                .thenComparing(LinhaVotacaoDTO::getNomeExibicao, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    // ---------------------------------------------------------------------

    private Reuniao buscarEntidade(Long reuniaoId) {
        return reuniaoRepository.findById(reuniaoId)
            .orElseThrow(() -> new RegraNegocioException("Reunião não encontrada."));
    }

    private void atualizarHistoricoDeTodasAsPautas(Reuniao reuniao) {
        for (Pauta pauta : reuniao.getPautas()) {
            registrarSnapshotInterno(pauta);
        }
    }

    private void registrarSnapshotInterno(Pauta pauta) {
        Long reuniaoId = pauta.getReuniao().getId();
        Long pautaId = pauta.getId();

        List<ParticipanteReuniao> todos = participanteReuniaoRepository.findByReuniaoIdOrderByNomeExibicaoAsc(reuniaoId);
        int total = todos.size();
        int aptos = 0;
        for (ParticipanteReuniao participante : todos) {
            // pautaId desta vez NAO e' nulo: uma decisao manual tomada so pra esta
            // pauta especifica (a partir da tela de votos) tambem conta aqui.
            if (reconhecimentoVotanteService.calcularStatus(reuniaoId, pautaId, participante.getIdentificador()).isValido()) {
                aptos++;
            }
        }

        RegistroPresenca registro = registroPresencaRepository.findByPautaId(pautaId).orElseGet(RegistroPresenca::new);
        registro.setPauta(pauta);
        registro.setParticipantesAtivos(total);
        registro.setConselheirosOnline(aptos);
        registro.setHorarioRegistro(LocalDateTime.now());
        registroPresencaRepository.save(registro);
    }

    /**
     * Adiciona um participante se ele ainda não existir (comparando pelo
     * identificador canonicalizado) - devolve a linha existente (self-healing
     * quaisquer duplicatas antigas, via {@link #buscarUnicoPorIdentificador})
     * ou a recém-criada, para o chamador poder atualizá-la em seguida (ex.:
     * status online - ver {@link #importar}). Devolve {@code null} apenas
     * quando o identificador é inválido (em branco).
     */
    private ParticipanteReuniao adicionarSeNovo(Reuniao reuniao, String identificadorBruto, String nomeExibicaoBruto,
                                                 OrigemParticipante origem) {
        String identificador = identificadorCanonico(reuniao.getId(), identificadorBruto);
        if (identificador.isBlank()) {
            return null;
        }
        ParticipanteReuniao existente = buscarUnicoPorIdentificador(reuniao.getId(), identificador);
        if (existente != null) {
            return existente;
        }
        String nomeExibicao =
            nomeExibicaoBruto == null || nomeExibicaoBruto.isBlank() ? identificador : nomeExibicaoBruto.trim();

        ParticipanteReuniao participante = new ParticipanteReuniao();
        participante.setReuniao(reuniao);
        participante.setIdentificador(identificador);
        participante.setNomeExibicao(nomeExibicao);
        participante.setOrigem(origem);
        participante.setDataRegistro(LocalDateTime.now());
        return participanteReuniaoRepository.save(participante);
    }

    /**
     * Normaliza e, se o identificador for um nome que corresponde a um conselheiro
     * cadastrado, troca pelo e-mail dele - assim quem aparece por nome numa
     * importação de presença (Teams, sem e-mail) e por e-mail em outra (votou) cai
     * na MESMA linha, em vez de gerar duas entradas para a mesma pessoa.
     */
    private String identificadorCanonico(Long reuniaoId, String identificadorBruto) {
        String identificador = normalizar(identificadorBruto);
        if (identificador.isBlank()) {
            return "";
        }
        return reconhecimentoVotanteService.canonicalizarIdentificador(reuniaoId, identificador);
    }

    /** Mesma convenção de identificador usada em toda a leitura de presença/votos: e-mail em minúsculas, ou nome normalizado. */
    private String normalizar(String valorBruto) {
        if (valorBruto == null) {
            return "";
        }
        String valor = valorBruto.trim();
        if (valor.isBlank()) {
            return "";
        }
        return valor.contains("@")
            ? valor.toLowerCase()
            : br.ufu.conselhos.votos.core.NormalizadorTexto.normalizar(valor);
    }

    private PresencaGeralResponseDTO montarResposta(Reuniao reuniao) {
        Long reuniaoId = reuniao.getId();
        List<ParticipanteReuniao> todos = participanteReuniaoRepository.findByReuniaoIdOrderByNomeExibicaoAsc(reuniaoId);

        int total = todos.size();
        int aptos = 0;
        Set<String> pendencias = new LinkedHashSet<>();
        List<ParticipantePresencaDTO> participantesDTO = new ArrayList<>();

        for (ParticipanteReuniao participante : todos) {
            // pautaId nulo: esta e' a visao "ao vivo", nao presa a nenhuma pauta -
            // so a decisao no escopo REUNIAO (e o cadastro na lista de conselheiros)
            // entram no calculo do status.
            StatusValidacao status = reconhecimentoVotanteService
                .calcularStatus(reuniaoId, null, participante.getIdentificador());
            boolean apto = status.isValido();
            boolean pendente = status.isPendente();
            if (apto) {
                aptos++;
            }
            if (pendente) {
                pendencias.add(participante.getIdentificador());
            }
            participantesDTO.add(ParticipantePresencaDTO.de(participante, apto, pendente));
        }

        return new PresencaGeralResponseDTO(total, aptos, participantesDTO, List.copyOf(pendencias), null, null);
    }
}
