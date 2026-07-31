package br.ufu.conselhos.votos.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Corpo da requisição para cadastrar na mão o voto de alguém que não veio na
 * planilha (ex.: votou pelo chat da reunião). O e-mail é opcional - quando
 * não souber, a secretaria informa só o nome, e o sistema usa o nome
 * (normalizado) como identificador dessa pessoa, igual já acontece com a
 * lista de presença sem e-mail.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoManualRequestDTO {

    private String email;

    private String nome;

    @NotBlank(message = "O voto e' obrigatorio")
    private String voto;
}
