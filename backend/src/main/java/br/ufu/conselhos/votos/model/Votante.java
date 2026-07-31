package br.ufu.conselhos.votos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Integrante do conselho habilitado a votar.
 *
 * Cadastrado pela secretaria na Tela 1 (planilha inicial com nome + e-mail
 * institucional), dentro do contexto de uma reuniao especifica ({@link #reuniao}).
 * O e-mail funciona como chave de validacao nos cruzamentos de cada pauta
 * DAQUELA reuniao: quem esta aqui e' automaticamente "reconhecido" e valido
 * nas pautas dela.
 *
 * <p>A lista de conselheiros e' propriedade da reuniao (mesmo padrao de
 * {@link Pauta}) - cada reuniao tem sua propria lista, independente das
 * demais. Isso e' proposital: remover alguem da lista de uma reuniao nao
 * pode afetar outras reunioes (nem passadas, nem futuras). O custo aceito e'
 * que uma reuniao nova comeca sem nenhum conselheiro - a secretaria precisa
 * importar/cadastrar a lista de novo a cada reuniao, mesmo que seja a mesma
 * composicao de sempre.
 */
@Entity
@Table(name = "votante", uniqueConstraints = @UniqueConstraint(columnNames = {"reuniao_id", "email"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Votante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reuniao_id", nullable = false)
    private Reuniao reuniao;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String email;

    /**
     * Permite desabilitar um votante sem apagar o historico de votos
     * ja registrados com o e-mail dele.
     */
    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "data_cadastro", nullable = false)
    private LocalDateTime dataCadastro = LocalDateTime.now();
}
