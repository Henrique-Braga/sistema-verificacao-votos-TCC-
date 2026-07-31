package br.ufu.conselhos.votos.model;

import br.ufu.conselhos.votos.model.enums.OrigemVoto;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Um voto individual importado da planilha exportada do Teams para uma pauta.
 *
 * O campo "status" e' um instantaneo (snapshot) calculado no momento da
 * importacao ou de uma decisao manual da secretaria - ver
 * {@link br.ufu.conselhos.votos.core.CalculadoraStatusVoto}.
 */
@Entity
@Table(name = "voto_importado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoImportado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pauta_id", nullable = false)
    private Pauta pauta;

    /**
     * E-mail exatamente como veio na planilha exportada do Teams.
     * Nao e' uma FK para Votante de proposito: o objetivo do sistema e'
     * justamente detectar e-mails que podem NAO estar cadastrados.
     */
    @Column(nullable = false)
    private String emailVotante;

    /**
     * Texto do voto exatamente como veio na planilha (ex.: "Sim", "Não",
     * "Abstenção", ou, no caso de uma pauta de eleicao de candidato, o nome
     * do candidato escolhido). O sistema nao restringe os valores possiveis
     * de voto - cada pauta pode ter opcoes de resposta diferentes (deliberacao
     * Sim/Nao/Abstencao ou eleicao entre varios candidatos), entao o texto e'
     * guardado como veio, com uma normalizacao leve apenas para os sinonimos
     * mais comuns de Sim/Nao/Abstencao (ver PlanilhaService.normalizarVoto).
     */
    @Column(nullable = false, length = 500)
    private String voto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusValidacao status;

    /**
     * De onde veio este voto - PLANILHA (reimportar a planilha da pauta
     * apaga e recria só os votos com essa origem) ou MANUAL (cadastrado
     * pela secretaria, ex.: alguém que votou pelo chat - sobrevive a
     * reimportações da planilha).
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigemVoto origem = OrigemVoto.PLANILHA;

    @Column(name = "data_importacao", nullable = false)
    private LocalDateTime dataImportacao = LocalDateTime.now();
}
