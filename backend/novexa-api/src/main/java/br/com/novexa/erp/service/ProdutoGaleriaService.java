package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.ProdutoGaleriaResponseDTO;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ProdutoImagemEntity;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import br.com.novexa.erp.storage.ProdutoImagemProcessador;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ProdutoGaleriaService {
    private static final int LIMITE_IMAGENS = 3;

    private final ProdutoRepository produtos;
    private final ProdutoImagemRepository imagens;
    private final ProdutoImagemProcessador processador;
    private final ArquivoStorageService storage;
    private final ProdutoImagemLinkSigner links;
    private final ProdutoImagemLimpezaService limpeza;
    private final CatalogoPublicoLojaService catalogo;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProdutoAuditoriaRepository auditoria;

    public ProdutoGaleriaService(ProdutoRepository produtos, ProdutoImagemRepository imagens,
            ProdutoImagemProcessador processador, ArquivoStorageService storage,
            ProdutoImagemLinkSigner links, ProdutoImagemLimpezaService limpeza,
            CatalogoPublicoLojaService catalogo) {
        this.produtos = produtos;
        this.imagens = imagens;
        this.processador = processador;
        this.storage = storage;
        this.links = links;
        this.limpeza = limpeza;
        this.catalogo = catalogo;
    }

    @Transactional(readOnly = true)
    public ProdutoGaleriaResponseDTO consultar(Long produtoId, UsuarioAutenticado usuario) {
        ProdutoEntity produto = buscar(produtoId, usuario.empresaId());
        return resposta(produto, listar(usuario.empresaId(), produtoId));
    }

    @Transactional
    public ProdutoGaleriaResponseDTO adicionar(Long produtoId, MultipartFile arquivo, UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        buscar(produtoId, empresaId); // Autoriza e verifica propriedade antes de decodificar o arquivo.
        if (listar(empresaId, produtoId).size() >= LIMITE_IMAGENS) {
            throw conflito("O produto já possui o limite de três imagens.");
        }
        MultipartFile preparado = processador.prepararArquivoWebp(arquivo);
        String caminhoNovo = storage.salvarImagemProduto(empresaId, produtoId, preparado);
        try {
            ProdutoEntity produto = buscarComLock(produtoId, empresaId);
            List<ProdutoImagemEntity> existentes = listar(empresaId, produtoId);
            if (existentes.size() >= LIMITE_IMAGENS) {
                throw conflito("O produto já possui o limite de três imagens.");
            }
            ProdutoImagemEntity imagem = novaImagem(produto, empresaId, (short) existentes.size(),
                    caminhoNovo, preparado.getSize());
            imagens.saveAndFlush(imagem);
            if (existentes.isEmpty()) produto.setImagemPath(caminhoNovo);
            produtos.saveAndFlush(produto);
            invalidarAposCommit(empresaId, produtoId, List.of(), caminhoNovo);
            return resposta(produto, listar(empresaId, produtoId));
        } catch (RuntimeException erro) {
            limparUploadAposRollback(caminhoNovo, empresaId, produtoId);
            throw erro;
        }
    }

    @Transactional
    public ProdutoGaleriaResponseDTO substituir(Long produtoId, UUID imagemId, MultipartFile arquivo,
                                                UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        buscar(produtoId, empresaId);
        MultipartFile preparado = processador.prepararArquivoWebp(arquivo);
        String caminhoNovo = storage.salvarImagemProduto(empresaId, produtoId, preparado);
        try {
            ProdutoEntity produto = buscarComLock(produtoId, empresaId);
            ProdutoImagemEntity imagem = buscarImagem(imagemId, produtoId, empresaId);
            String caminhoAntigo = imagem.getObjetoPath();
            imagem.setObjetoPath(caminhoNovo);
            imagem.setTamanhoBytes(preparado.getSize());
            imagens.saveAndFlush(imagem);
            if (imagem.getPosicao() == 0) produto.setImagemPath(caminhoNovo);
            produtos.saveAndFlush(produto);
            invalidarAposCommit(empresaId, produtoId, List.of(caminhoAntigo), caminhoNovo);
            return resposta(produto, listar(empresaId, produtoId));
        } catch (RuntimeException erro) {
            limparUploadAposRollback(caminhoNovo, empresaId, produtoId);
            throw erro;
        }
    }

    @Transactional
    public ProdutoGaleriaResponseDTO definirPrincipal(Long produtoId, UUID imagemId, UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        ProdutoEntity produto = buscarComLock(produtoId, empresaId);
        List<ProdutoImagemEntity> ordem = listar(empresaId, produtoId);
        ProdutoImagemEntity escolhida = encontrar(ordem, imagemId);
        if (escolhida == null) throw naoEncontrada("Imagem não encontrada para o produto.");
        if (escolhida.getPosicao() != 0) {
            List<ProdutoImagemEntity> novaOrdem = new ArrayList<>();
            novaOrdem.add(escolhida);
            ordem.stream().filter(item -> !item.getId().equals(imagemId)).forEach(novaOrdem::add);
            aplicarOrdem(novaOrdem);
            produto.setImagemPath(escolhida.getObjetoPath());
            produtos.saveAndFlush(produto);
            imagens.flush();
            invalidarAposCommit(empresaId, produtoId, List.of(), null);
        }
        return resposta(produto, listar(empresaId, produtoId));
    }

    @Transactional
    public ProdutoGaleriaResponseDTO moverComplementar(Long produtoId, UUID imagemId, int posicao,
                                                       UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        ProdutoEntity produto = buscarComLock(produtoId, empresaId);
        List<ProdutoImagemEntity> ordem = listar(empresaId, produtoId);
        ProdutoImagemEntity alvo = encontrar(ordem, imagemId);
        if (alvo == null || alvo.getPosicao() == 0) throw naoEncontrada("Imagem complementar não encontrada.");
        if (posicao < 1 || posicao > 2 || posicao >= ordem.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A posição deve ser 1 ou 2 e estar ocupada.");
        }
        int indiceAtual = ordem.indexOf(alvo);
        ordem.remove(indiceAtual);
        ordem.add(posicao, alvo);
        aplicarOrdem(ordem);
        imagens.flush();
        invalidarAposCommit(empresaId, produtoId, List.of(), null);
        return resposta(produto, listar(empresaId, produtoId));
    }

    @Transactional
    public ProdutoGaleriaResponseDTO remover(Long produtoId, UUID imagemId, UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        ProdutoEntity produto = buscarComLock(produtoId, empresaId);
        List<ProdutoImagemEntity> ordem = listar(empresaId, produtoId);
        ProdutoImagemEntity removida = encontrar(ordem, imagemId);
        if (removida == null) throw naoEncontrada("Imagem não encontrada para o produto.");
        String caminhoAntigo = removida.getObjetoPath();
        ordem.remove(removida);
        imagens.delete(removida);
        aplicarOrdem(ordem);
        produto.setImagemPath(ordem.isEmpty() ? null : ordem.get(0).getObjetoPath());
        produtos.saveAndFlush(produto);
        imagens.flush();
        invalidarAposCommit(empresaId, produtoId, List.of(caminhoAntigo), null);
        return resposta(produto, listar(empresaId, produtoId));
    }

    /** Preserva o endpoint legado: o POST sempre substitui a principal sem remover complementares. */
    @Transactional
    public ProdutoEntity substituirPrincipal(Long produtoId, MultipartFile arquivo, UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        buscar(produtoId, empresaId);
        MultipartFile preparado = processador.prepararArquivoWebp(arquivo);
        String caminhoNovo = storage.salvarImagemProduto(empresaId, produtoId, preparado);
        try {
            ProdutoEntity produto = buscarComLock(produtoId, empresaId);
            List<ProdutoImagemEntity> ordem = listar(empresaId, produtoId);
            String caminhoAntigo = produto.getImagemPath();
            if (ordem.isEmpty()) {
                ProdutoImagemEntity principal = novaImagem(produto, empresaId, (short) 0, caminhoNovo,
                        preparado.getSize());
                imagens.saveAndFlush(principal);
            } else {
                ProdutoImagemEntity principal = ordem.get(0);
                if (principal.getPosicao() != 0) {
                    aplicarOrdem(ordem);
                    principal = ordem.get(0);
                }
                principal.setObjetoPath(caminhoNovo);
                principal.setTamanhoBytes(preparado.getSize());
                imagens.saveAndFlush(principal);
            }
            produto.setImagemPath(caminhoNovo);
            produtos.saveAndFlush(produto);
            invalidarAposCommit(empresaId, produtoId,
                    caminhoAntigo == null ? List.of() : List.of(caminhoAntigo), caminhoNovo);
            return produto;
        } catch (RuntimeException erro) {
            limparUploadAposRollback(caminhoNovo, empresaId, produtoId);
            throw erro;
        }
    }

    /** Preserva o endpoint legado e promove automaticamente a primeira complementar. */
    @Transactional
    public ProdutoEntity removerPrincipal(Long produtoId, UsuarioAutenticado usuario) {
        Long empresaId = usuario.empresaId();
        ProdutoEntity produto = buscarComLock(produtoId, empresaId);
        List<ProdutoImagemEntity> ordem = listar(empresaId, produtoId);
        String caminhoAntigo = produto.getImagemPath();
        if (!ordem.isEmpty()) {
            imagens.delete(ordem.remove(0));
            aplicarOrdem(ordem);
        }
        produto.setImagemPath(ordem.isEmpty() ? null : ordem.get(0).getObjetoPath());
        produtos.saveAndFlush(produto);
        imagens.flush();
        invalidarAposCommit(empresaId, produtoId,
                caminhoAntigo == null ? List.of() : List.of(caminhoAntigo), null);
        return produto;
    }

    private ProdutoGaleriaResponseDTO resposta(ProdutoEntity produto, List<ProdutoImagemEntity> imagensProduto) {
        List<ProdutoGaleriaResponseDTO.Imagem> itens = imagensProduto.stream().map(imagem -> {
            String url = imagem.getPosicao() == 0
                    ? storage.obterUrlPublica(imagem.getObjetoPath(), imagem.getEmpresaId(), produto.getId())
                    : urlGaleria(imagem);
            return new ProdutoGaleriaResponseDTO.Imagem(imagem.getId(), url, imagem.getPosicao(),
                    imagem.getPosicao() == 0, imagem.getTamanhoBytes());
        }).toList();
        return new ProdutoGaleriaResponseDTO(produto.getId(), itens.size(), itens);
    }

    public String urlGaleria(ProdutoImagemEntity imagem) {
        if (imagemRetirada(imagem.getEmpresaId(), imagem.getProduto().getId(), imagem.getObjetoPath())) return null;
        var link = links.urlGaleria(imagem.getId(), imagem.getObjetoPath(), imagem.getEmpresaId(),
                imagem.getProduto().getId());
        return link == null
                ? storage.obterUrlPublica(imagem.getObjetoPath(), imagem.getEmpresaId(), imagem.getProduto().getId())
                : link.url();
    }

    private boolean imagemRetirada(Long empresaId, Long produtoId, String objetoPath) {
        return objetoPath != null && auditoria != null
                && auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                empresaId, produtoId, ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA, objetoPath,
                ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA);
    }

    private ProdutoEntity buscar(Long produtoId, Long empresaId) {
        return produtos.findByIdAndEmpresaId(produtoId, empresaId)
                .orElseThrow(() -> naoEncontrada("Produto não encontrado para a empresa informada."));
    }

    private ProdutoEntity buscarComLock(Long produtoId, Long empresaId) {
        return produtos.findByIdAndEmpresaIdWithLock(produtoId, empresaId)
                .orElseThrow(() -> naoEncontrada("Produto não encontrado para a empresa informada."));
    }

    private ProdutoImagemEntity buscarImagem(UUID imagemId, Long produtoId, Long empresaId) {
        return imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, empresaId, produtoId)
                .orElseThrow(() -> naoEncontrada("Imagem não encontrada para o produto."));
    }

    private List<ProdutoImagemEntity> listar(Long empresaId, Long produtoId) {
        return imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(empresaId, produtoId);
    }

    private ProdutoImagemEntity novaImagem(ProdutoEntity produto, Long empresaId, short posicao,
                                           String caminho, long tamanho) {
        ProdutoImagemEntity imagem = new ProdutoImagemEntity();
        imagem.setEmpresaId(empresaId);
        imagem.setProduto(produto);
        imagem.setPosicao(posicao);
        imagem.setObjetoPath(caminho);
        imagem.setTamanhoBytes(tamanho);
        return imagem;
    }

    private ProdutoImagemEntity encontrar(List<ProdutoImagemEntity> itens, UUID id) {
        return itens.stream().filter(item -> item.getId().equals(id)).findFirst().orElse(null);
    }

    private void aplicarOrdem(List<ProdutoImagemEntity> itens) {
        for (int i = 0; i < itens.size(); i++) itens.get(i).setPosicao((short) i);
        imagens.saveAll(itens);
    }

    private void invalidarAposCommit(Long empresaId, Long produtoId, List<String> caminhosAntigos,
                                     String caminhoNovo) {
        TransactionSynchronization acoes = new TransactionSynchronization() {
            @Override public void afterCommit() {
                catalogo.invalidarEmpresa(empresaId);
                caminhosAntigos.stream().filter(c -> c != null && !c.isBlank())
                        .forEach(c -> limpeza.agendar(c, empresaId, produtoId));
            }
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED && caminhoNovo != null)
                    limpeza.agendar(caminhoNovo, empresaId, produtoId);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(acoes);
        } else {
            catalogo.invalidarEmpresa(empresaId);
            caminhosAntigos.stream().filter(c -> c != null && !c.isBlank())
                    .forEach(c -> limpeza.agendar(c, empresaId, produtoId));
        }
    }

    private void limparUploadAposRollback(String caminho, Long empresaId, Long produtoId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            limpeza.agendar(caminho, empresaId, produtoId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) limpeza.agendar(caminho, empresaId, produtoId);
            }
        });
    }

    private ResponseStatusException naoEncontrada(String mensagem) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, mensagem);
    }

    private ResponseStatusException conflito(String mensagem) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
    }
}
