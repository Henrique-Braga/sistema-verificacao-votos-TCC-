package br.ufu.conselhos.votos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de quantos participantes estavam ativos na reuniao no momento em
 * que uma pauta especifica foi votada (aba "Lista de Presença").
 *
 * Guarda dois numeros, cruzando os e-mails da planilha de presenca com a
 * lista de conselheiros cadastrada:
 *   - conselheirosOnline: quantos desses participantes SAO conselheiros
 *     (tem direito a voto).
 *   - participantesAtivos: o TOTAL de participantes na planilha (inclui
 *     conselheiros e convidados/outros sem direito a voto).
 */
@Entity
@Table(name = "registro_presenca")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegistroPresenca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pauta_id", nullable = false)
    private Pauta pauta;

    /** Total de participantes na planilha de presenca (conselheiros + convidados/outros). */
    @Column(nullable = false)
    private int participantesAtivos;

    /** Quantos dos participantes acima sao conselheiros cadastrados (tem direito a voto). */
    @Column(nullable = false)
    private int conselheirosOnline;

    @Column(name = "horario_registro", nullable = false)
    private LocalDateTime horarioRegistro = LocalDateTime.now();
}
