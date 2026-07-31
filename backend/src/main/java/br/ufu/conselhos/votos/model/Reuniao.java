package br.ufu.conselhos.votos.model;

import br.ufu.conselhos.votos.model.enums.StatusReuniao;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Reuniao de um conselho da universidade, realizada via Microsoft Teams
 * (Tela 3 - Reunioes e Pautas).
 */
@Entity
@Table(name = "reuniao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Reuniao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ex.: CONSUN, CONGRAD, CONPEP, CONDIR - Instituto de Computacao. */
    @Column(nullable = false)
    private String conselho;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false)
    private LocalTime horario;

    @Column(name = "link_teams")
    private String linkTeams;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusReuniao status = StatusReuniao.AGENDADA;

    @OneToMany(mappedBy = "reuniao", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Pauta> pautas = new ArrayList<>();

    /** Lista de conselheiros cadastrada especificamente para esta reuniao - ver Javadoc de {@link Votante}. */
    @OneToMany(mappedBy = "reuniao", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Votante> votantes = new ArrayList<>();
}
