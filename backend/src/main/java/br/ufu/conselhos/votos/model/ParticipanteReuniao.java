package br.ufu.conselhos.votos.model;

import br.ufu.conselhos.votos.model.enums.OrigemParticipante;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Uma pessoa presente na reunião - a lista de presença de verdade, viva e
 * editável (diferente de {@link RegistroPresenca}, que é só o retrato
 * numérico de uma pauta específica, recalculado a partir desta lista - ver
 * {@link br.ufu.conselhos.votos.service.PresencaGeralService}).
 *
 * Existe uma lista só por reunião (não uma por pauta), pra secretaria poder
 * conferir a presença a qualquer momento — inclusive antes de a primeira
 * pauta ser cadastrada ou votada — sem precisar selecionar uma pauta
 * primeiro, e sem ter que subir a mesma planilha várias vezes. Se um
 * participante "tem direito a voto" (é conselheiro apto) NÃO é guardado
 * aqui - é sempre calculado ao vivo por
 * {@link br.ufu.conselhos.votos.service.ReconhecimentoVotanteService}, para
 * refletir decisões manuais tomadas a qualquer momento.
 */
@Entity
@Table(name = "participante_reuniao", uniqueConstraints = @UniqueConstraint(columnNames = {"reuniao_id", "identificador"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipanteReuniao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reuniao_id", nullable = false)
    private Reuniao reuniao;

    /**
     * E-mail em minúsculas (se veio com "@") ou nome normalizado caso
     * contrário — mesma convenção usada em toda a leitura de presença/votos.
     */
    @Column(nullable = false)
    private String identificador;

    /** Texto original (nome ou e-mail como veio na planilha), só para exibição. */
    @Column(nullable = false)
    private String nomeExibicao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigemParticipante origem;

    /**
     * Está online NESTE MOMENTO, segundo a última planilha/relatório de
     * presença importado que mencionava esta pessoa (coluna "Atividade" do
     * relatório do Teams - ver {@link br.ufu.conselhos.votos.service.PlanilhaService.ParticipanteImportado}).
     * Atualizado a cada importação de presença, só para quem aparece no
     * arquivo daquela vez - quem não é mencionado num arquivo mantém o
     * último valor conhecido (o sistema não assume que alguém saiu só porque
     * uma importação específica não fala dela). Começa {@code true} pra
     * quem entra na lista por voto ou cadastro manual (assume-se presente no
     * momento do voto/cadastro), até a próxima importação de presença dizer
     * o contrário.
     */
    @Column(nullable = false)
    private Boolean online = Boolean.TRUE;

    @Column(name = "data_registro", nullable = false)
    private LocalDateTime dataRegistro = LocalDateTime.now();
}
