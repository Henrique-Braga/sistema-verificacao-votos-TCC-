package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.enums.StatusConselheiroApto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma linha da "Lista de conselheiros aptos" de uma reunião — ver
 * {@link br.ufu.conselhos.votos.service.PresencaGeralService#listarConselheirosAptos}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConselheiroAptoDTO {

    private String identificador;
    private String nomeExibicao;
    private StatusConselheiroApto status;
}
