package br.ufu.conselhos.votos.model;

import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Decisao manual da secretaria sobre um voto de e-mail nao reconhecido
 * (validar ou negar), tomada a partir do pop-up de validacao.
 *
 * - Quando escopo = PAUTA: "pauta" e' preenchida, e a decisao vale so para
 *   aquela pauta especifica.
 * - Quando escopo = REUNIAO: "pauta" fica nula, e a decisao vale para
 *   qualquer pauta da mesma reuniao (inclusive pautas futuras que ainda vao
 *   ser importadas) - e' a opcao "Aplicar esta decisao a todas as pautas
 *   restantes desta reuniao" do mockup.
 */
@Entity
@Table(name = "decisao_manual")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DecisaoManual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String emailVotante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reuniao_id", nullable = false)
    private Reuniao reuniao;

    /** Preenchida apenas quando o escopo da decisao e' PAUTA. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pauta_id")
    private Pauta pauta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EscopoDecisao escopo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDecisao decisao;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora = LocalDateTime.now();
}
