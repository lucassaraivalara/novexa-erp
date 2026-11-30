package br.com.novexa.erp.dto;

import br.com.novexa.erp.entity.ClassificacaoOnline;
import java.time.LocalDateTime;

public record ClassificacaoOnlineDTO(ClassificacaoOnline classificacao, String justificativa,
                                     Long revisorId, LocalDateTime revisadoEm) { }
