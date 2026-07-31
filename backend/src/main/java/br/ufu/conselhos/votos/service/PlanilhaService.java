package br.ufu.conselhos.votos.service;

import br.ufu.conselhos.votos.core.NormalizadorTexto;
import br.ufu.conselhos.votos.dto.ConselheiroAptoDTO;
import br.ufu.conselhos.votos.dto.VotoResultadoDTO;
import br.ufu.conselhos.votos.exception.RegraNegocioException;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Centraliza toda a leitura e escrita de planilhas Excel (.xlsx) do sistema,
 * usando Apache POI. Mantido separado dos servicos de negocio para que a
 * logica de cruzamento (CruzamentoVotosService) nao precise conhecer detalhes
 * de formato de arquivo.
 */
@Service
public class PlanilhaService {

    /** Uma linha (nome + e-mail) lida da planilha de votantes (Tela 1). */
    public record LinhaVotante(String nome, String email) {
    }

    /**
     * Uma linha (e-mail + voto) lida da planilha de votos de uma pauta (Tela 2).
     * "voto" e' o texto da resposta como veio na planilha - pode ser uma
     * deliberacao (Sim/Nao/Abstencao) ou, numa pauta de eleicao, o nome de
     * um candidato. O sistema nao restringe os valores possiveis.
     *
     * <p>"nome" vem da coluna "Name"/"Nome" da exportacao real do Microsoft
     * Forms/Teams (ver {@link #lerVotos}) - fica em branco no formato
     * simplificado de duas colunas, que nao traz essa informacao.
     * {@link PresencaGeralService#registrarParticipanteApartirDeVoto} usa
     * esse nome para casar o voto com uma linha de presenca ja existente que
     * so tem o nome (relatorio de presenca do Teams, que nao traz e-mail),
     * evitando cadastrar a mesma pessoa duas vezes quando ela nao e' um
     * conselheiro cadastrado (nesse caso a canonicalizacao via lista de
     * conselheiros nao tem como ajudar).
     */
    public record LinhaVoto(String email, String voto, String nome) {
    }

    /**
     * Le a planilha de votantes. Espera duas colunas, nessa ordem, com
     * cabecalho na primeira linha: "Nome" | "E-mail" (o nome das colunas em
     * si nao importa, apenas a ordem - coluna 0 = nome, coluna 1 = e-mail).
     *
     * <p>Depois de ler, confere duplicidade de e-mail dentro da propria planilha - ver
     * {@link #removendoDuplicatasOuFalhando}.
     */
    public List<LinhaVotante> lerVotantes(MultipartFile arquivo) {
        List<LinhaVotante> linhas = new ArrayList<>();
        try (InputStream in = arquivo.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue; // pula o cabecalho
                }
                String nome = valorCelula(row, 0, formatter);
                String email = valorCelula(row, 1, formatter);
                if (nome.isBlank() && email.isBlank()) {
                    continue; // linha em branco no meio/fim da planilha
                }
                if (email.isBlank()) {
                    throw new RegraNegocioException(
                        "Linha " + (row.getRowNum() + 1) + " da planilha de votantes esta sem e-mail.");
                }
                linhas.add(new LinhaVotante(nome.trim(), email.trim().toLowerCase()));
            }
        } catch (IOException e) {
            throw new RegraNegocioException("Nao foi possivel ler a planilha de votantes: " + e.getMessage());
        }
        return removendoDuplicatasOuFalhando(linhas);
    }

    /**
     * Confere e-mail repetido dentro da PRÓPRIA planilha de conselheiros, antes de importar.
     * Dois casos possíveis:
     *
     * <p><b>Mesma pessoa duplicada</b> (mesmo e-mail, mesmo nome em mais de uma linha - ex.:
     * planilha com linha repetida por engano): inofensivo, é só mantida a primeira ocorrência,
     * sem avisar nada - {@link VotanteService#importarPlanilha} já trataria isso do mesmo jeito
     * de qualquer forma (a segunda linha só "atualizaria" o mesmo registro com os mesmos dados).
     *
     * <p><b>Duas pessoas diferentes com o mesmo e-mail</b> (nomes diferentes associados ao mesmo
     * e-mail - tipicamente um erro de digitação na planilha institucional): isso é sério, porque
     * sem essa checagem {@link VotanteService#importarPlanilha} processaria as linhas em ordem e
     * a segunda pessoa SUBSTITUIRIA silenciosamente o nome da primeira sob o mesmo e-mail - a
     * primeira pessoa simplesmente desapareceria da lista de conselheiros, sem erro nenhum. Por
     * isso a importação inteira é barrada aqui, listando TODOS os conflitos encontrados de uma
     * vez, para a secretaria corrigir a planilha antes de tentar de novo.
     */
    private List<LinhaVotante> removendoDuplicatasOuFalhando(List<LinhaVotante> linhas) {
        Map<String, LinhaVotante> primeiraOcorrenciaPorEmail = new LinkedHashMap<>();
        Map<String, Map<String, String>> nomesPorEmail = new LinkedHashMap<>();
        for (LinhaVotante linha : linhas) {
            String chaveEmail = linha.email().toLowerCase();
            primeiraOcorrenciaPorEmail.putIfAbsent(chaveEmail, linha);
            nomesPorEmail
                .computeIfAbsent(chaveEmail, k -> new LinkedHashMap<>())
                .putIfAbsent(NormalizadorTexto.normalizar(linha.nome()), linha.nome());
        }

        List<String> conflitos = new ArrayList<>();
        for (Map.Entry<String, Map<String, String>> entry : nomesPorEmail.entrySet()) {
            if (entry.getValue().size() > 1) {
                conflitos.add(entry.getKey() + " (" + String.join(" / ", entry.getValue().values()) + ")");
            }
        }
        if (!conflitos.isEmpty()) {
            throw new RegraNegocioException(
                "A planilha tem o mesmo e-mail associado a nomes diferentes - corrija antes de "
                    + "importar: " + String.join("; ", conflitos));
        }

        return new ArrayList<>(primeiraOcorrenciaPorEmail.values());
    }

    /**
     * Le a planilha de votos de uma pauta. Suporta dois formatos:
     *
     * <p><b>1) Exportacao real do Microsoft Forms/Teams</b> - colunas tipicas
     * "ID | Start time | Completion time | Email | Name | <texto da pergunta>".
     * Nesse caso o e-mail e' localizado pelo cabecalho da coluna (procura por
     * "Email"/"E-mail"), e o voto e' o conteudo da ultima coluna com cabecalho
     * preenchido (a pergunta da votacao em si, seja ela uma deliberacao
     * Sim/Nao/Abstencao ou uma eleicao entre candidatos).
     *
     * <p><b>2) Planilha simplificada de duas colunas</b> - "E-mail" | "Voto",
     * sem uma coluna de cabecalho reconhecivel como e-mail - usada como
     * fallback caso a coluna de e-mail nao seja encontrada pelo nome. Nesse
     * formato nao ha coluna de nome, entao {@link LinhaVoto#nome()} vem vazio.
     */
    public List<LinhaVoto> lerVotos(MultipartFile arquivo) {
        List<LinhaVoto> linhas = new ArrayList<>();
        try (InputStream in = arquivo.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            Row cabecalho = sheet.getRow(0);
            if (cabecalho == null) {
                throw new RegraNegocioException("A planilha de votos enviada esta vazia.");
            }

            int colunaEmail = localizarColunaEmail(cabecalho, formatter);
            int colunaVoto = colunaEmail >= 0
                ? localizarUltimaColunaComCabecalho(cabecalho, formatter)
                : 1;
            int colunaNome = colunaEmail >= 0 ? localizarColunaNome(cabecalho, formatter) : -1;
            if (colunaEmail < 0) {
                colunaEmail = 0;
            }

            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue;
                }
                String email = valorCelula(row, colunaEmail, formatter);
                String votoTexto = valorCelula(row, colunaVoto, formatter);
                String nome = valorCelula(row, colunaNome, formatter);
                if (email.isBlank() && votoTexto.isBlank()) {
                    continue;
                }
                if (email.isBlank()) {
                    throw new RegraNegocioException(
                        "Linha " + (row.getRowNum() + 1) + " da planilha de votos esta sem e-mail.");
                }
                linhas.add(new LinhaVoto(email.trim().toLowerCase(), normalizarVoto(votoTexto), nome.trim()));
            }
        } catch (IOException e) {
            throw new RegraNegocioException("Nao foi possivel ler a planilha de votos: " + e.getMessage());
        }
        return linhas;
    }

    /**
     * Um participante lido da planilha/relatório de presença, já deduplicado,
     * com o estado "está online agora" calculado a partir da coluna
     * "Atividade" (Ingressou/Saiu) quando ela existe no arquivo - ver
     * {@link #lerParticipantesPresenca}.
     */
    public record ParticipanteImportado(String identificador, boolean online) {
    }

    /**
     * Le a planilha/relatorio de presenca e retorna a lista de participantes
     * unicos - um por participante (linhas repetidas da mesma pessoa, comuns
     * em relatorios de presenca quando alguem entra/sai varias vezes da
     * reuniao, sao consolidadas numa unica entrada).
     *
     * <p>Suporta dois formatos bem diferentes na pratica:
     *
     * <p><b>1) Planilha Excel de verdade (.xlsx/.xls)</b> - localiza a coluna
     * de e-mail pelo cabecalho ("email"/"e-mail"); se nao achar, tenta a
     * coluna de nome ("nome"/"nome completo"/"name"); se nao achar nenhuma das
     * duas, usa a coluna A como identificador. Normalmente nao tem coluna de
     * atividade (e' uma lista simples, nao um log de eventos), entao todo
     * mundo entra como {@code online = true}.
     *
     * <p><b>2) Relatorio de atividades/presenca exportado direto do Teams</b> -
     * o download "Lista de participantes"/"Meeting Attendance List" do Teams
     * nao e' um arquivo Excel binario de verdade: e' um texto delimitado por
     * tabulacao, normalmente em UTF-16 (com BOM), mesmo vindo com extensao
     * ".csv" ou ".xls". Colunas tipicas: "Nome Completo | Atividade | Carimbo
     * de data/hora" - sem e-mail, porque muitos tenants do Teams nao incluem
     * e-mail nesse relatorio por padrao de privacidade. O sistema detecta esse
     * formato pelos primeiros bytes do arquivo (nao comecam com a assinatura
     * de um .xlsx/.xls real) e le como texto, localizando a coluna de nome e,
     * quando existe, a coluna "Atividade" ("Ingressou"/"Saiu"): como as linhas
     * vem em ordem cronologica, a ULTIMA ocorrencia de cada pessoa no arquivo
     * decide se ela esta online agora ("Ingressou" = true, "Saiu" = false).
     *
     * <p>Em ambos os casos, o identificador final e' um e-mail (se o valor
     * contiver "@") ou um nome normalizado (sem acentos/caixa/espacos extras)
     * caso contrario - {@link ReconhecimentoVotanteService} sabe comparar os
     * dois tipos com a lista de conselheiros cadastrada.
     */
    public List<ParticipanteImportado> lerParticipantesPresenca(MultipartFile arquivo) {
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new RegraNegocioException("Nao foi possivel ler o arquivo de presenca: " + e.getMessage());
        }
        if (bytes.length == 0) {
            throw new RegraNegocioException("A planilha de presença enviada está vazia.");
        }
        return pareceArquivoExcel(bytes)
            ? lerParticipantesPresencaExcel(bytes)
            : lerParticipantesPresencaTexto(bytes);
    }

    /** Le participantes de um arquivo Excel (.xlsx/.xls) de verdade - normalmente sem coluna de atividade. */
    private List<ParticipanteImportado> lerParticipantesPresencaExcel(byte[] bytes) {
        LinkedHashMap<String, Boolean> participantes = new LinkedHashMap<>();
        try (InputStream in = new ByteArrayInputStream(bytes); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            Row cabecalho = sheet.getRow(0);
            if (cabecalho == null) {
                throw new RegraNegocioException("A planilha de presença enviada está vazia.");
            }

            int colunaEmail = localizarColunaEmail(cabecalho, formatter);
            int colunaIdentificador = colunaEmail;
            if (colunaIdentificador < 0) {
                colunaIdentificador = localizarColunaNome(cabecalho, formatter);
            }
            if (colunaIdentificador < 0) {
                colunaIdentificador = 0;
            }
            int colunaAtividade = localizarColunaAtividade(cabecalho, formatter);

            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue;
                }
                String identificador = normalizarIdentificadorParticipante(
                    valorCelula(row, colunaIdentificador, formatter));
                if (identificador.isBlank()) {
                    continue;
                }
                boolean online = colunaAtividade < 0
                    || interpretarAtividade(valorCelula(row, colunaAtividade, formatter));
                participantes.put(identificador, online);
            }
        } catch (IOException e) {
            throw new RegraNegocioException("Nao foi possivel ler a planilha de presenca: " + e.getMessage());
        }
        return participantes.entrySet().stream()
            .map(e -> new ParticipanteImportado(e.getKey(), e.getValue()))
            .toList();
    }

    /**
     * Le participantes de um relatorio de presenca em formato texto (o que o
     * Teams realmente exporta - ver Javadoc de {@link #lerParticipantesPresenca}).
     * Procura a primeira linha que pareca um cabecalho reconhecivel (com uma
     * coluna de e-mail ou de nome), le as linhas seguintes ate encontrar uma
     * linha em branco (fim da tabela - relatorios completos do Teams tem
     * varias secoes separadas por linhas em branco) ou o fim do arquivo.
     */
    private List<ParticipanteImportado> lerParticipantesPresencaTexto(byte[] bytes) {
        String conteudo = decodificarTexto(bytes);
        String[] linhas = conteudo.split("\r\n|\r|\n");

        int indiceCabecalho = -1;
        String delimitador = "\t";
        String[] celulasCabecalho = null;
        for (int i = 0; i < linhas.length; i++) {
            String linha = linhas[i];
            if (linha.isBlank()) {
                continue;
            }
            String delimitadorLinha = linha.contains("\t") ? "\t" : ",";
            String[] celulas = linha.split(delimitadorLinha, -1);
            if (celulas.length < 2) {
                continue;
            }
            boolean temColunaReconhecivel = false;
            for (String celula : celulas) {
                if (pareceTextoColunaEmail(celula) || pareceTextoColunaNome(celula)) {
                    temColunaReconhecivel = true;
                    break;
                }
            }
            if (temColunaReconhecivel) {
                indiceCabecalho = i;
                delimitador = delimitadorLinha;
                celulasCabecalho = celulas;
                break;
            }
        }

        if (indiceCabecalho < 0 || celulasCabecalho == null) {
            throw new RegraNegocioException(
                "Não foi possível identificar as colunas da planilha de presença (nenhuma coluna de "
                    + "nome ou e-mail foi encontrada).");
        }

        int colunaEmail = -1;
        int colunaNome = -1;
        int colunaAtividade = -1;
        for (int i = 0; i < celulasCabecalho.length; i++) {
            String texto = celulasCabecalho[i];
            if (pareceTextoColunaEmail(texto)) {
                colunaEmail = i;
            } else if (colunaNome < 0 && pareceTextoColunaNome(texto)) {
                colunaNome = i;
            } else if (colunaAtividade < 0 && pareceTextoColunaAtividade(texto)) {
                colunaAtividade = i;
            }
        }
        int colunaIdentificador = colunaEmail >= 0 ? colunaEmail : colunaNome;

        // LinkedHashMap: preserva a ordem de primeira aparicao, mas o valor (online) e'
        // sobrescrito a cada nova ocorrencia da mesma pessoa - como as linhas do relatorio
        // do Teams vem em ordem cronologica, a ULTIMA ocorrencia decide o estado atual.
        LinkedHashMap<String, Boolean> participantes = new LinkedHashMap<>();
        for (int i = indiceCabecalho + 1; i < linhas.length; i++) {
            String linha = linhas[i];
            if (linha.isBlank()) {
                break; // fim da tabela (secoes seguintes do relatorio nao interessam aqui)
            }
            String[] celulas = linha.split(delimitador, -1);
            if (colunaIdentificador < 0 || colunaIdentificador >= celulas.length) {
                continue;
            }
            String identificador = normalizarIdentificadorParticipante(celulas[colunaIdentificador]);
            if (identificador.isBlank()) {
                continue;
            }
            boolean online = colunaAtividade < 0 || colunaAtividade >= celulas.length
                || interpretarAtividade(celulas[colunaAtividade]);
            participantes.put(identificador, online);
        }
        return participantes.entrySet().stream()
            .map(e -> new ParticipanteImportado(e.getKey(), e.getValue()))
            .toList();
    }

    /**
     * Decodifica os bytes do arquivo como texto, detectando BOM UTF-16 (o
     * formato que o Teams realmente usa nesse relatorio) ou UTF-8; sem BOM
     * reconhecido, assume UTF-8.
     */
    private String decodificarTexto(byte[] bytes) {
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE);
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * Reconhece pelos primeiros bytes se o arquivo e' um Excel de verdade:
     * assinatura ZIP (.xlsx, "PK") ou OLE2 (.xls antigo). Qualquer outra coisa
     * (texto puro, como o relatorio que o Teams exporta) cai no leitor de
     * texto.
     */
    private boolean pareceArquivoExcel(byte[] bytes) {
        if (bytes.length < 4) {
            return false;
        }
        if ((bytes[0] & 0xFF) == 0x50 && (bytes[1] & 0xFF) == 0x4B) {
            return true; // "PK" - ZIP (.xlsx)
        }
        return (bytes[0] & 0xFF) == 0xD0 && (bytes[1] & 0xFF) == 0xCF
            && (bytes[2] & 0xFF) == 0x11 && (bytes[3] & 0xFF) == 0xE0; // OLE2 (.xls)
    }

    private boolean pareceTextoColunaEmail(String texto) {
        String normalizado = removerAcentos(texto).trim().toUpperCase().replace("-", "").replace(" ", "");
        return normalizado.contains("EMAIL");
    }

    /**
     * Reconhece cabecalhos de nome por igualdade exata (apos normalizar) -
     * diferente da busca por e-mail, que aceita "contains". Isso evita que uma
     * coluna como "Nome da reunião" (comum na secao de resumo de relatorios
     * completos do Teams) seja confundida com a coluna de nome do
     * participante.
     */
    private boolean pareceTextoColunaNome(String texto) {
        String normalizado = removerAcentos(texto).trim().toUpperCase();
        return normalizado.equals("NOME") || normalizado.equals("NOME COMPLETO")
            || normalizado.equals("NAME") || normalizado.equals("FULL NAME");
    }

    /**
     * Mesma ideia de {@link #pareceTextoColunaNome}, mas para celulas de
     * cabecalho de uma planilha Excel real.
     */
    private int localizarColunaNome(Row cabecalho, DataFormatter formatter) {
        for (Cell cell : cabecalho) {
            if (pareceTextoColunaNome(formatter.formatCellValue(cell))) {
                return cell.getColumnIndex();
            }
        }
        return -1;
    }

    /** Reconhece o cabeçalho "Atividade" do relatório de presença do Teams (Ingressou/Saiu). */
    private boolean pareceTextoColunaAtividade(String texto) {
        String normalizado = removerAcentos(texto).trim().toUpperCase();
        return normalizado.equals("ATIVIDADE") || normalizado.equals("ACTIVITY");
    }

    /** Mesma ideia de {@link #pareceTextoColunaAtividade}, mas para células de cabeçalho de uma planilha Excel real. */
    private int localizarColunaAtividade(Row cabecalho, DataFormatter formatter) {
        for (Cell cell : cabecalho) {
            if (pareceTextoColunaAtividade(formatter.formatCellValue(cell))) {
                return cell.getColumnIndex();
            }
        }
        return -1;
    }

    /**
     * Interpreta o texto de uma célula da coluna "Atividade" do relatório do
     * Teams: "Ingressou"/"Joined" significa que a pessoa está online naquele
     * evento; "Saiu"/"Left" significa que não está. Qualquer texto não
     * reconhecido é tratado como "online" por segurança (evita marcar alguém
     * como ausente por um texto inesperado).
     */
    private boolean interpretarAtividade(String texto) {
        String normalizado = removerAcentos(texto).trim().toUpperCase();
        if (normalizado.equals("SAIU") || normalizado.equals("LEFT")) {
            return false;
        }
        return true;
    }

    /**
     * Identificador final de um participante: e-mail em minusculas (se o
     * valor contiver "@") ou nome normalizado (sem acentos/caixa/espacos
     * extras) caso contrario. Usado tanto para montar a lista deduplicada
     * quanto, do outro lado, por {@link ReconhecimentoVotanteService} para
     * decidir como comparar com a lista de conselheiros.
     */
    private String normalizarIdentificadorParticipante(String valorBruto) {
        if (valorBruto == null) {
            return "";
        }
        String valor = valorBruto.trim();
        if (valor.isBlank()) {
            return "";
        }
        return valor.contains("@") ? valor.toLowerCase() : NormalizadorTexto.normalizar(valor);
    }

    /** Gera um CSV (compativel com Excel) com o resultado validado de uma pauta, para download. */
    public byte[] exportarVotosValidadosCsv(List<VotoResultadoDTO> resultado) {
        StringBuilder csv = new StringBuilder();
        csv.append("email,voto,status\n");
        for (VotoResultadoDTO v : resultado) {
            csv.append(csvEscapar(v.getEmail())).append(',')
               .append(csvEscapar(v.getVoto())).append(',')
               .append(csvEscapar(String.valueOf(v.getStatus()))).append('\n');
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Gera um CSV (compativel com Excel) com a "Lista de conselheiros aptos" de uma reunião, para download. */
    public byte[] exportarConselheirosAptosCsv(List<ConselheiroAptoDTO> lista) {
        StringBuilder csv = new StringBuilder();
        csv.append("nome,identificador,status\n");
        for (ConselheiroAptoDTO c : lista) {
            csv.append(csvEscapar(c.getNomeExibicao())).append(',')
               .append(csvEscapar(c.getIdentificador())).append(',')
               .append(csvEscapar(String.valueOf(c.getStatus()))).append('\n');
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------------

    private String valorCelula(Row row, int indiceColuna, DataFormatter formatter) {
        if (indiceColuna < 0) {
            return "";
        }
        Cell cell = row.getCell(indiceColuna, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    /**
     * Procura, na linha de cabecalho, uma coluna cujo texto seja "email" ou
     * "e-mail" (sem diferenciar maiusculas/acentos/hifen). Retorna -1 se nao
     * encontrar - nesse caso o chamador usa o formato simplificado (coluna A).
     */
    private int localizarColunaEmail(Row cabecalho, DataFormatter formatter) {
        for (Cell cell : cabecalho) {
            String texto = removerAcentos(formatter.formatCellValue(cell))
                .trim().toUpperCase().replace("-", "").replace(" ", "");
            if (texto.contains("EMAIL")) {
                return cell.getColumnIndex();
            }
        }
        return -1;
    }

    /** Retorna o indice da ultima coluna da linha de cabecalho que tem algum texto preenchido. */
    private int localizarUltimaColunaComCabecalho(Row cabecalho, DataFormatter formatter) {
        int ultima = 1;
        for (Cell cell : cabecalho) {
            if (!formatter.formatCellValue(cell).isBlank()) {
                ultima = Math.max(ultima, cell.getColumnIndex());
            }
        }
        return ultima;
    }

    /**
     * Normaliza o texto do voto: sinonimos comuns de Sim/Nao/Abstencao viram
     * a forma canonica (para facilitar leitura/apuracao de pautas de
     * deliberacao), e qualquer outro texto (ex.: nome de candidato, numa
     * pauta de eleicao) e' mantido exatamente como veio na planilha - o
     * sistema nao restringe quais respostas sao "validas".
     */
    private String normalizarVoto(String textoOriginal) {
        String texto = removerAcentos(textoOriginal).trim().toUpperCase();
        return switch (texto) {
            case "SIM", "S", "APROVADO", "APROVA" -> "Sim";
            case "NAO", "N", "REPROVADO", "REPROVA" -> "Não";
            case "ABSTENCAO", "ABSTENCO", "ABST" -> "Abstenção";
            default -> textoOriginal.trim();
        };
    }

    private String removerAcentos(String texto) {
        if (texto == null) {
            return "";
        }
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return normalizado.replaceAll("\\p{M}", "");
    }

    /** Escapa um campo para CSV (aspas duplas ao redor, e "" para aspas internas) quando necessario. */
    private String csvEscapar(String valor) {
        if (valor == null) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }
}
