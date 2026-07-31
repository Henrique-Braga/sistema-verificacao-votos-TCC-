package br.ufu.conselhos.votos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pauta votada dentro de uma reuniao de conselho.
 * Cada pauta gera seu proprio ciclo de cruzamento de votos (Tela 2).
 */
@Entity
@Table(name = "pauta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pauta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reuniao_id", nullable = false)
    private Reuniao reuniao;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 1000)
    private String descricao;

    /** Ordem de exibicao/votacao da pauta dentro da reuniao. */
    private int ordem;
}
