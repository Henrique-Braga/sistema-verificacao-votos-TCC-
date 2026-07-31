package br.ufu.conselhos.votos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Resposta do endpoint de importacao da planilha de votos de uma pauta.
 *
 * "pendencias" traz, em ordem, os e-mails que ainda precisam de uma decisao
 * manual da secretaria - o front-end usa essa lista pra abrir o pop-up de
 * validacao um de cada vez (a mesma logica de "fila de pendencias" do mockup).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ImportarVotosResponseDTO {

    private List<VotoResultadoDTO> resultado;
    private List<String> pendencias;
}
