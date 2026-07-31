package br.ufu.conselhos.votos.dto;

import br.ufu.conselhos.votos.model.VotoImportado;
import br.ufu.conselhos.votos.model.enums.OrigemVoto;
import br.ufu.conselhos.votos.model.enums.StatusValidacao;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uma linha da tabela "Resultado do cruzamento" (Tela 2). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoResultadoDTO {

    private Long id;
    private String email;

    /** Texto do voto como veio na planilha (ex.: "Sim", "Não", ou o nome de um candidato). */
    private String voto;
    private StatusValidacao status;

    /** true quando o e-mail nao esta na lista de votantes (precisa de acao da secretaria se pendente). */
    private boolean foraDaLista;

    /** PLANILHA (importado do arquivo) ou MANUAL (cadastrado à mão pela secretaria, ex.: voto do chat). */
    private OrigemVoto origem;

    public static VotoResultadoDTO de(VotoImportado v, boolean foraDaLista) {
        return new VotoResultadoDTO(v.getId(), v.getEmailVotante(), v.getVoto(), v.getStatus(), foraDaLista, v.getOrigem());
    }
}
