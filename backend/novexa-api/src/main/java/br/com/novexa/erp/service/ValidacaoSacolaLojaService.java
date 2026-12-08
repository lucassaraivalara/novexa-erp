package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.ValidacaoSacolaLojaRequestDTO;
import br.com.novexa.erp.dto.ValidacaoSacolaLojaResponseDTO;
import br.com.novexa.erp.dto.ValidacaoSacolaLojaResponseDTO.Motivo;
import br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.math.BigDecimal;

@Service
public class ValidacaoSacolaLojaService {
    private final LojaVirtualRepository lojas;
    private final PublicacaoProdutoLojaRepository publicacoes;
    private final DisponibilidadeLojaVirtualService disponibilidade;

    public ValidacaoSacolaLojaService(LojaVirtualRepository lojas,
            PublicacaoProdutoLojaRepository publicacoes,
            DisponibilidadeLojaVirtualService disponibilidade) {
        this.lojas = lojas;
        this.publicacoes = publicacoes;
        this.disponibilidade = disponibilidade;
    }

    @Transactional(readOnly = true)
    public ValidacaoSacolaLojaResponseDTO validar(UUID publicId, ValidacaoSacolaLojaRequestDTO pedido) {
        var refs = pedido.itens().stream().map(ValidacaoSacolaLojaRequestDTO.Item::productRef).toList();
        if (new HashSet<>(refs).size() != refs.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada productRef deve aparecer uma única vez na sacola.");
        }

        var loja = lojas.findByPublicIdAndAtivoTrue(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loja virtual não encontrada."));
        Map<String, PublicacaoProdutoLojaEntity> porRef = publicacoes
                .findByEmpresa_IdAndLoja_IdAndProductRefIn(
                        loja.getEmpresa().getId(), loja.getId(), refs)
                .stream().collect(Collectors.toMap(PublicacaoProdutoLojaEntity::getProductRef, Function.identity()));

        List<ValidacaoSacolaLojaResponseDTO.Item> itens = pedido.itens().stream()
                .map(item -> validarItem(item, porRef.get(item.productRef())))
                .toList();
        return new ValidacaoSacolaLojaResponseDTO(itens.stream().allMatch(
                ValidacaoSacolaLojaResponseDTO.Item::valido), itens);
    }

    private ValidacaoSacolaLojaResponseDTO.Item validarItem(
            ValidacaoSacolaLojaRequestDTO.Item pedido, PublicacaoProdutoLojaEntity vinculo) {
        List<Motivo> motivos = new ArrayList<>();
        if (vinculo == null) {
            motivos.add(Motivo.PRODUTO_NAO_ENCONTRADO);
            return resposta(pedido, null, false, null, null, null, null, null, motivos);
        }

        var estado = disponibilidade.avaliar(vinculo.getProduto(), vinculo.isPublicado());
        if (estado.elegibilidade().elegibilidadeOnline() == ElegibilidadePublicacaoService.StatusOnline.RESTRICTED) {
            motivos.add(Motivo.PRODUTO_RESTRITO);
            return resposta(pedido, null, false, null, null, null,
                    estado.elegibilidade().elegibilidadeOnline(),
                    estado.elegibilidade().motivoElegibilidade(), motivos);
        }
        if (!vinculo.isPublicado()) {
            motivos.add(Motivo.PRODUTO_NAO_PUBLICADO);
            return resposta(pedido, null, false, null, null, null,
                    estado.elegibilidade().elegibilidadeOnline(),
                    estado.elegibilidade().motivoElegibilidade(), motivos);
        }
        if (!estado.elegibilidade().elegivel()) {
            motivos.add(switch (estado.elegibilidade().elegibilidadeOnline()) {
                case RESTRICTED -> Motivo.PRODUTO_RESTRITO;
                case INDETERMINATE -> Motivo.ELEGIBILIDADE_INDETERMINADA;
                case APPROVED -> Motivo.valueOf(estado.elegibilidade().motivo().name());
            });
            return resposta(pedido, null, false, null, null, null,
                    estado.elegibilidade().elegibilidadeOnline(),
                    estado.elegibilidade().motivoElegibilidade(), motivos);
        }
        var precoAtual = vinculo.getProduto().getPrecoVenda();
        boolean precoAlterado = pedido.precoCatalogo().compareTo(precoAtual) != 0;
        if (precoAlterado) motivos.add(Motivo.PRECO_ALTERADO);

        if (estado.quantidadeMaxima() != null
                && pedido.quantidade().compareTo(estado.quantidadeMaxima()) > 0) {
            motivos.add(Motivo.QUANTIDADE_INDISPONIVEL);
        }
        return resposta(pedido, precoAtual, precoAlterado, estado.disponibilidade(),
                estado.quantidadeMaxima(), estado.estoqueBaixo(),
                estado.elegibilidade().elegibilidadeOnline(),
                estado.elegibilidade().motivoElegibilidade(), motivos);
    }

    private ValidacaoSacolaLojaResponseDTO.Item resposta(ValidacaoSacolaLojaRequestDTO.Item pedido,
            BigDecimal precoAtual, Boolean precoAlterado,
            DisponibilidadeLojaVirtualService.Estado estado, BigDecimal quantidadeMaxima,
            Boolean estoqueBaixo, ElegibilidadePublicacaoService.StatusOnline elegibilidadeOnline,
            String motivoElegibilidade, List<Motivo> motivos) {
        boolean alteracao = Boolean.TRUE.equals(precoAlterado);
        return new ValidacaoSacolaLojaResponseDTO.Item(pedido.productRef(),
                pedido.quantidade() == null ? null : pedido.quantidade().intValueExact(), precoAtual,
                alteracao, estado, quantidadeMaxima, estoqueBaixo, elegibilidadeOnline, motivoElegibilidade,
                motivos.isEmpty(), List.copyOf(motivos));
    }
}
