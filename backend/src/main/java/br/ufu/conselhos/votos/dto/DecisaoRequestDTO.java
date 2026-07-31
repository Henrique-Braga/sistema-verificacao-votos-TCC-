package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.enums.EscopoDecisao;
import br.ufu.conselhos.votos.model.enums.TipoDecisao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Corpo da requisicao do pop-up de validacao: qual identificador (e-mail,
 * ou nome quando o participante veio de uma planilha de presenca sem
 * e-mail), qual decisao (validar/negar) e qual o escopo (so esta pauta, ou
 * toda a reuniao).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DecisaoRequestDTO {

    @NotBlank(message = "O identificador (e-mail ou nome) e' obrigatorio")
    private String email;

    @NotNull(message = "A decisao (VALIDAR/NEGAR) e' obrigatoria")
    private TipoDecisao decisao;

    @NotNull(message = "O escopo (PAUTA/REUNIAO) e' obrigatorio")
    private EscopoDecisao escopo;
}
