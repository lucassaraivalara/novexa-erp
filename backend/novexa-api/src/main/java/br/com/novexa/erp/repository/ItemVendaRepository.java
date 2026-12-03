package br.com.novexa.erp.repository;

import br.com.novexa.erp.entity.ItemVendaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ItemVendaRepository extends JpaRepository<ItemVendaEntity, Long> {
    java.util.Optional<ItemVendaEntity> findByIdAndVendaEmpresaId(Long id, Long empresaId);
    List<ItemVendaEntity> findByVendaId(Long vendaId);

    @Query("select count(i) > 0 from ItemVendaEntity i where i.venda.empresa.id = :empresaId and i.produto.id = :produtoId and i.venda.status = br.com.novexa.erp.entity.StatusVenda.FATURADA")
    boolean existsVendaFaturadaComProduto(Long empresaId, Long produtoId);

    @Query("select count(distinct i.venda.id) from ItemVendaEntity i where i.venda.empresa.id = :empresaId and i.produto.id = :produtoId and i.venda.status = br.com.novexa.erp.entity.StatusVenda.ABERTA")
    long contarVendasAbertasComProduto(Long empresaId, Long produtoId);
}
