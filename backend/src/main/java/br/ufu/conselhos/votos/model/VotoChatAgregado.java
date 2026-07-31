package br.ufu.conselhos.votos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Contagem agregada (sem identificar quem votou) de votos recebidos pelo
 * chat da reunião para uma opção de uma pauta - a secretaria só informa
 * "quantas pessoas no chat votaram nesta opção", sem cadastrar cada uma
 * individualmente (ver {@link br.ufu.conselhos.votos.model.VotoImportado}
 * para o cadastro individual, usado quando a secretaria sabe quem é a
 * pessoa e quer registrar o voto dela de verdade).
 */
@Entity
@Table(name = "voto_chat_agregado", uniqueConstraints = @UniqueConstraint(columnNames = {"pauta_id", "opcao"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoChatAgregado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pauta_id", nullable = false)
    private Pauta pauta;

    /** Texto da opção de voto (ex.: "Sim", "Não", "Abstenção", ou nome de um candidato). */
    @Column(nullable = false, length = 500)
    private String opcao;

    @Column(nullable = false)
    private int quantidade;
}
