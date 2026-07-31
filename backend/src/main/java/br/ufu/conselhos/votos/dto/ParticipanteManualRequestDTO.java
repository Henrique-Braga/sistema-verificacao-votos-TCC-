package br.ufu.conselhos.votos.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Corpo da requisição para adicionar manualmente alguém à lista de presença de uma pauta. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipanteManualRequestDTO {

    @NotBlank(message = "Informe o e-mail ou o nome do participante")
    private String identificador;
}
