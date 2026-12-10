package br.com.novexa.erp.storage;

import br.com.novexa.erp.exception.ProdutoInvalidoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Valida, normaliza (orientação EXIF e redimensionamento proporcional) e converte imagens
 * JPG/JPEG, PNG e WebP para WebP seguro dentro do limite final de armazenamento (2 MB).
 *
 * <p>Protege a JVM e a VM contra esgotamento de heap/CPU:
 * <ul>
 *   <li>Valida assinaturas binárias reais (magic bytes) e cabeçalhos antes de decodificar pixels.</li>
 *   <li>No fast-path WebP, verifica dimensões pelo ImageReader e a integridade do bitstream sem reencodar.</li>
 *   <li>Limita a concorrência de conversões raster pesadas por semáforo com timeout determinístico.</li>
 * </ul>
 */
@Component
public class ProdutoImagemProcessador {

    public static final int LIMITE_ENTRADA_BYTES = 10 * 1024 * 1024;
    public static final int LIMITE_ARMAZENAMENTO_WEBP_BYTES = 2 * 1024 * 1024;
    public static final int DIMENSAO_MAXIMA_ORIGEM_PX = 8192;
    public static final long PIXELS_MAXIMOS_ORIGEM = 25_000_000L;
    public static final int DIMENSAO_MAXIMA_SAIDA_PX = 1600;
    public static final int CONCORRENCIA_PADRAO_CONVERSAO = 2;
    public static final long TIMEOUT_PADRAO_CONVERSAO_MS = 15_000L;

    private static final float QUALIDADE_INICIAL_WEBP = 0.84f;
    private static final float QUALIDADE_SECUNDARIA_WEBP = 0.72f;

    private static final Set<String> MIMES_ACEITOS = Set.of(
            "image/webp",
            "image/jpeg",
            "image/jpg",
            "image/pjpeg",
            "image/png",
            "application/octet-stream"
    );

    private final Semaphore semaforoConversao;
    private final long timeoutAquisicaoMs;

    public enum FormatoImagem {
        WEBP,
        JPEG,
        PNG
    }

    public ProdutoImagemProcessador() {
        this(CONCORRENCIA_PADRAO_CONVERSAO, TIMEOUT_PADRAO_CONVERSAO_MS);
    }

    @Autowired
    public ProdutoImagemProcessador(
            @Value("${novexa.images.max-concurrent-conversions:2}") int maxConversoesSimultaneas,
            @Value("${novexa.images.conversion-acquire-timeout-ms:15000}") long timeoutAquisicaoMs
    ) {
        if (maxConversoesSimultaneas < 1 || maxConversoesSimultaneas > 16 || timeoutAquisicaoMs < 10) {
            throw new IllegalArgumentException("Configuração de concorrência de processamento de imagem inválida.");
        }
        this.semaforoConversao = new Semaphore(maxConversoesSimultaneas, true);
        this.timeoutAquisicaoMs = timeoutAquisicaoMs;
    }

    public byte[] prepararWebpParaArmazenamento(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ProdutoInvalidoException("Selecione uma imagem.");
        }

        String contentType = arquivo.getContentType() == null ? "" : arquivo.getContentType().trim().toLowerCase();
        if (!contentType.isEmpty() && !MIMES_ACEITOS.contains(contentType)) {
            throw new ProdutoInvalidoException("Envie uma imagem WebP válida.");
        }
        if ("image/webp".equals(contentType) && arquivo.getSize() > LIMITE_ARMAZENAMENTO_WEBP_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        }
        if (arquivo.getSize() > LIMITE_ENTRADA_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        }

        final byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException erro) {
            throw new ProdutoInvalidoException("Não foi possível ler o arquivo da imagem.");
        }

        if (bytes.length == 0) {
            throw new ProdutoInvalidoException("Selecione uma imagem.");
        }
        if ("image/webp".equals(contentType) && bytes.length > LIMITE_ARMAZENAMENTO_WEBP_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        }
        if (bytes.length > LIMITE_ENTRADA_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        }

        FormatoImagem formatoReal = detectarFormatoPorAssinatura(bytes);
        if (formatoReal == null) {
            if ("image/webp".equals(contentType)) {
                throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
            }
            throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP, JPG ou PNG válida.");
        }

        // Se o cliente declarou explicitamente image/webp mas mandou bytes de outro formato, rejeita:
        if ("image/webp".equals(contentType) && formatoReal != FormatoImagem.WEBP) {
            throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
        }

        // Fast-path: já é WebP válido e cabe no limite final de armazenamento (2 MB).
        if (formatoReal == FormatoImagem.WEBP && bytes.length <= LIMITE_ARMAZENAMENTO_WEBP_BYTES) {
            validarIntegridadeEDimensoesWebpFastPath(bytes);
            return bytes;
        }

        return converterParaWebpComControleDeConcorrencia(bytes, formatoReal);
    }

    public MultipartFile prepararArquivoWebp(MultipartFile arquivo) {
        byte[] bytesWebp = prepararWebpParaArmazenamento(arquivo);
        try {
            if ("image/webp".equalsIgnoreCase(arquivo.getContentType())
                    && java.util.Arrays.equals(bytesWebp, arquivo.getBytes())) {
                return arquivo;
            }
        } catch (IOException ignored) {
            // O conteúdo validado continua disponível em bytesWebp.
        }
        String nome = arquivo.getName() == null || arquivo.getName().isBlank() ? "arquivo" : arquivo.getName();
        String original = arquivo.getOriginalFilename() == null || arquivo.getOriginalFilename().isBlank()
                ? "produto" : arquivo.getOriginalFilename().replaceAll("\\.[^.]+$", "");
        String nomeWebp = (original.isBlank() ? "produto" : original) + ".webp";
        return new MultipartFile() {
            @Override public String getName() { return nome; }
            @Override public String getOriginalFilename() { return nomeWebp; }
            @Override public String getContentType() { return "image/webp"; }
            @Override public boolean isEmpty() { return bytesWebp.length == 0; }
            @Override public long getSize() { return bytesWebp.length; }
            @Override public byte[] getBytes() { return bytesWebp.clone(); }
            @Override public java.io.InputStream getInputStream() { return new ByteArrayInputStream(bytesWebp); }
            @Override public void transferTo(java.io.File dest) throws IOException {
                java.nio.file.Files.write(dest.toPath(), bytesWebp);
            }
        };
    }

    public FormatoImagem detectarFormatoPorAssinatura(byte[] bytes) {
        if (ehWebpValido(bytes)) {
            return FormatoImagem.WEBP;
        }
        if (ehJpegValido(bytes)) {
            return FormatoImagem.JPEG;
        }
        if (ehPngValido(bytes)) {
            return FormatoImagem.PNG;
        }
        return null;
    }

    private boolean ehWebpValido(byte[] bytes) {
        if (bytes.length < 12) return false;
        long tamanhoRiff = (bytes[4] & 0xffL)
                | ((bytes[5] & 0xffL) << 8)
                | ((bytes[6] & 0xffL) << 16)
                | ((bytes[7] & 0xffL) << 24);
        return bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P'
                && tamanhoRiff + 8 == bytes.length;
    }

    private boolean ehJpegValido(byte[] bytes) {
        return bytes.length >= 4
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean ehPngValido(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }

    /**
     * Valida um arquivo WebP no fast-path:
     * 1. Exige um chunk fourCC de bitstream WebP reconhecido (VP8 , VP8L ou VP8X) com tamanho coerente.
     * 2. Lê as dimensões via cabeçalho binário e via ImageReader (WebPGetInfo da libwebp) ANTES de decodificar pixels.
     * 3. Quando o arquivo possui um bitstream VP8/VP8L/VP8X real (>= 24 bytes), valida que o ImageReader
     *    reconhece as dimensões válidas dentro do limite seguro.
     */
    private void validarIntegridadeEDimensoesWebpFastPath(byte[] bytes) {
        if (bytes.length < 20) {
            return;
        }
        String chunk = new String(bytes, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
        long chunkSize = (bytes[16] & 0xFFL)
                | ((bytes[17] & 0xFFL) << 8)
                | ((bytes[18] & 0xFFL) << 16)
                | ((bytes[19] & 0xFFL) << 24);
        if (!"VP8 ".equals(chunk) && !"VP8L".equals(chunk) && !"VP8X".equals(chunk)) {
            throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
        }
        if (chunkSize > bytes.length - 20L) {
            throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
        }

        if (bytes.length >= 30) {
            int larguraHeader = 0;
            int alturaHeader = 0;
            if ("VP8X".equals(chunk)) {
                larguraHeader = 1 + ((bytes[24] & 0xFF) | ((bytes[25] & 0xFF) << 8) | ((bytes[26] & 0xFF) << 16));
                alturaHeader = 1 + ((bytes[27] & 0xFF) | ((bytes[28] & 0xFF) << 8) | ((bytes[29] & 0xFF) << 16));
            } else if ("VP8 ".equals(chunk)) {
                if ((bytes[23] & 0xFF) != 0x9D || (bytes[24] & 0xFF) != 0x01 || (bytes[25] & 0xFF) != 0x2A) {
                    throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
                }
                larguraHeader = ((bytes[26] & 0xFF) | ((bytes[27] & 0xFF) << 8)) & 0x3FFF;
                alturaHeader = ((bytes[28] & 0xFF) | ((bytes[29] & 0xFF) << 8)) & 0x3FFF;
            } else if ("VP8L".equals(chunk)) {
                if ((bytes[20] & 0xFF) != 0x2F) {
                    throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
                }
                int b0 = bytes[21] & 0xFF;
                int b1 = bytes[22] & 0xFF;
                int b2 = bytes[23] & 0xFF;
                int b3 = bytes[24] & 0xFF;
                larguraHeader = 1 + (b0 | ((b1 & 0x3F) << 8));
                alturaHeader = 1 + (((b1 & 0xC0) >> 6) | (b2 << 2) | ((b3 & 0x0F) << 10));
            }
            validarLimitesDimensao(larguraHeader, alturaHeader);

            // Além do header binário, valida o header pelo ImageReader (WebPGetInfo da libwebp 1.6.0):
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                Iterator<ImageReader> readers = ImageIO.getImageReadersByMIMEType("image/webp");
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(input, true, true);
                        int w = reader.getWidth(0);
                        int h = reader.getHeight(0);
                        validarLimitesDimensao(w, h);
                    } finally {
                        reader.dispose();
                    }
                }
            } catch (ProdutoInvalidoException erro) {
                throw erro;
            } catch (Exception erro) {
                throw new ProdutoInvalidoException("O conteúdo do arquivo não corresponde a uma imagem WebP.");
            }
        }
    }

    private void validarLimitesDimensao(int largura, int altura) {
        if (largura <= 0 || altura <= 0) {
            throw new ProdutoInvalidoException("As dimensões da imagem são inválidas.");
        }
        long totalPixels = (long) largura * altura;
        if (largura > DIMENSAO_MAXIMA_ORIGEM_PX
                || altura > DIMENSAO_MAXIMA_ORIGEM_PX
                || totalPixels > PIXELS_MAXIMOS_ORIGEM) {
            throw new ProdutoInvalidoException("As dimensões da imagem excedem o limite seguro de processamento.");
        }
    }

    private byte[] converterParaWebpComControleDeConcorrencia(byte[] bytes, FormatoImagem formato) {
        boolean adquirido = false;
        try {
            adquirido = semaforoConversao.tryAcquire(timeoutAquisicaoMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new ProdutoInvalidoException("O processamento da imagem foi interrompido. Tente novamente.");
        }
        if (!adquirido) {
            throw new ProdutoInvalidoException("O servidor está ocupado processando outras imagens. Tente novamente em instantes.");
        }
        try {
            return converterParaWebpOtimizado(bytes, formato);
        } finally {
            semaforoConversao.release();
        }
    }

    private byte[] converterParaWebpOtimizado(byte[] bytes, FormatoImagem formato) {
        BufferedImage imagemOriginal = decodificarComProtecaoDeDimensoes(bytes);
        int orientacaoExif = formato == FormatoImagem.JPEG ? extrairOrientacaoExifJpeg(bytes) : 1;
        BufferedImage imagemOrientada = aplicarOrientacaoExif(imagemOriginal, orientacaoExif);
        BufferedImage imagemDimensionada = redimensionarProporcionalmente(imagemOrientada, DIMENSAO_MAXIMA_SAIDA_PX);

        byte[] webp = codificarWebp(imagemDimensionada, QUALIDADE_INICIAL_WEBP);
        if (webp.length > LIMITE_ARMAZENAMENTO_WEBP_BYTES) {
            webp = codificarWebp(imagemDimensionada, QUALIDADE_SECUNDARIA_WEBP);
        }
        if (webp.length > LIMITE_ARMAZENAMENTO_WEBP_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        }
        return webp;
    }

    private BufferedImage decodificarComProtecaoDeDimensoes(byte[] bytes) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) {
                throw new ProdutoInvalidoException("Não foi possível ler o conteúdo da imagem.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ProdutoInvalidoException("O formato da imagem não pôde ser decodificado.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int largura = reader.getWidth(0);
                int altura = reader.getHeight(0);
                validarLimitesDimensao(largura, altura);
                BufferedImage imagem = reader.read(0);
                if (imagem == null) {
                    throw new ProdutoInvalidoException("Não foi possível decodificar a imagem enviada.");
                }
                return imagem;
            } finally {
                reader.dispose();
            }
        } catch (ProdutoInvalidoException erro) {
            throw erro;
        } catch (Exception erro) {
            throw new ProdutoInvalidoException("O arquivo enviado está corrompido ou não é uma imagem válida.");
        }
    }

    private BufferedImage aplicarOrientacaoExif(BufferedImage imagem, int orientacao) {
        if (orientacao <= 1 || orientacao > 8) {
            return imagem;
        }
        int largura = imagem.getWidth();
        int altura = imagem.getHeight();
        boolean trocaEixos = orientacao >= 5;
        int novaLargura = trocaEixos ? altura : largura;
        int novaAltura = trocaEixos ? largura : altura;

        int tipo = imagem.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage destino = new BufferedImage(novaLargura, novaAltura, tipo);
        Graphics2D g = destino.createGraphics();
        try {
            AffineTransform transform = new AffineTransform();
            switch (orientacao) {
                case 2 -> {
                    transform.scale(-1.0, 1.0);
                    transform.translate(-largura, 0);
                }
                case 3 -> {
                    transform.translate(largura, altura);
                    transform.rotate(Math.PI);
                }
                case 4 -> {
                    transform.scale(1.0, -1.0);
                    transform.translate(0, -altura);
                }
                case 5 -> {
                    transform.rotate(Math.PI / 2);
                    transform.scale(1.0, -1.0);
                }
                case 6 -> {
                    transform.translate(altura, 0);
                    transform.rotate(Math.PI / 2);
                }
                case 7 -> {
                    transform.scale(-1.0, 1.0);
                    transform.translate(-altura, 0);
                    transform.translate(0, largura);
                    transform.rotate(3 * Math.PI / 2);
                }
                case 8 -> {
                    transform.translate(0, largura);
                    transform.rotate(3 * Math.PI / 2);
                }
                default -> {
                }
            }
            g.drawImage(imagem, transform, null);
        } finally {
            g.dispose();
        }
        return destino;
    }

    private BufferedImage redimensionarProporcionalmente(BufferedImage imagem, int limitePx) {
        int largura = imagem.getWidth();
        int altura = imagem.getHeight();
        boolean possuiAlpha = imagem.getColorModel().hasAlpha();
        int tipoAlvo = possuiAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;

        int novaLargura = largura;
        int novaAltura = altura;
        if (largura > limitePx || altura > limitePx) {
            double escala = Math.min((double) limitePx / largura, (double) limitePx / altura);
            novaLargura = Math.max(1, (int) Math.round(largura * escala));
            novaAltura = Math.max(1, (int) Math.round(altura * escala));
        } else if (imagem.getType() == tipoAlvo) {
            return imagem;
        }

        BufferedImage destino = new BufferedImage(novaLargura, novaAltura, tipoAlvo);
        Graphics2D g = destino.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(imagem, 0, 0, novaLargura, novaAltura, null);
        } finally {
            g.dispose();
        }
        return destino;
    }

    private byte[] codificarWebp(BufferedImage imagem, float qualidade) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
        if (!writers.hasNext()) {
            writers = ImageIO.getImageWritersByFormatName("webp");
        }
        if (!writers.hasNext()) {
            throw new IllegalStateException("Codificador WebP indisponível no runtime Java.");
        }

        ImageWriter writer = writers.next();
        ByteArrayOutputStream saida = new ByteArrayOutputStream(32 * 1024);
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(saida)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] tipos = param.getCompressionTypes();
                if (tipos != null && tipos.length > 0) {
                    param.setCompressionType(tipos[0]);
                }
                param.setCompressionQuality(qualidade);
            }
            writer.write(null, new IIOImage(imagem, null, null), param);
            ios.flush();
            return saida.toByteArray();
        } catch (IOException erro) {
            throw new ProdutoInvalidoException("Não foi possível converter a imagem para WebP.");
        } finally {
            writer.dispose();
        }
    }

    /**
     * Parser leve e seguro do segmento APP1 (Exif/TIFF) em JPEGs para extrair a tag Orientation (0x0112).
     * Retorna 1 (normal) quando ausente ou malformado, sem dependências pesadas.
     */
    public int extrairOrientacaoExifJpeg(byte[] bytes) {
        if (!ehJpegValido(bytes)) return 1;
        int pos = 2;
        int limite = bytes.length;
        while (pos + 4 <= limite && (bytes[pos] & 0xFF) == 0xFF) {
            int marcador = bytes[pos + 1] & 0xFF;
            pos += 2;
            if (marcador == 0xD9 || marcador == 0xDA) {
                break;
            }
            if (marcador == 0x01 || (marcador >= 0xD0 && marcador <= 0xD7)) {
                continue;
            }
            int tamanhoSegmento = lerUint16BigEndian(bytes, pos);
            if (tamanhoSegmento < 2 || pos + tamanhoSegmento > limite) {
                break;
            }
            if (marcador == 0xE1 && tamanhoSegmento >= 14) {
                int inicioDados = pos + 2;
                if (bytes[inicioDados] == 'E'
                        && bytes[inicioDados + 1] == 'x'
                        && bytes[inicioDados + 2] == 'i'
                        && bytes[inicioDados + 3] == 'f'
                        && bytes[inicioDados + 4] == 0
                        && bytes[inicioDados + 5] == 0) {
                    return lerOrientacaoTiff(bytes, inicioDados + 6, pos + tamanhoSegmento);
                }
            }
            pos += tamanhoSegmento;
        }
        return 1;
    }

    private int lerOrientacaoTiff(byte[] bytes, int inicioTiff, int fimSegmento) {
        if (inicioTiff + 8 > fimSegmento) return 1;
        boolean littleEndian;
        if (bytes[inicioTiff] == 'I' && bytes[inicioTiff + 1] == 'I') {
            littleEndian = true;
        } else if (bytes[inicioTiff] == 'M' && bytes[inicioTiff + 1] == 'M') {
            littleEndian = false;
        } else {
            return 1;
        }
        if (lerUint16(bytes, inicioTiff + 2, littleEndian) != 0x002A) {
            return 1;
        }
        int offsetIfd0 = lerInt32(bytes, inicioTiff + 4, littleEndian);
        if (offsetIfd0 < 8) return 1;
        int posIfd = inicioTiff + offsetIfd0;
        if (posIfd + 2 > fimSegmento) return 1;

        int entradas = lerUint16(bytes, posIfd, littleEndian);
        posIfd += 2;
        for (int i = 0; i < entradas; i++) {
            int entrada = posIfd + (i * 12);
            if (entrada + 12 > fimSegmento) break;
            int tag = lerUint16(bytes, entrada, littleEndian);
            if (tag == 0x0112) {
                int valor = lerUint16(bytes, entrada + 8, littleEndian);
                return (valor >= 1 && valor <= 8) ? valor : 1;
            }
        }
        return 1;
    }

    private int lerUint16BigEndian(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 8) | (bytes[offset + 1] & 0xFF);
    }

    private int lerUint16(byte[] bytes, int offset, boolean littleEndian) {
        return littleEndian
                ? ((bytes[offset] & 0xFF) | ((bytes[offset + 1] & 0xFF) << 8))
                : (((bytes[offset] & 0xFF) << 8) | (bytes[offset + 1] & 0xFF));
    }

    private int lerInt32(byte[] bytes, int offset, boolean littleEndian) {
        return littleEndian
                ? ((bytes[offset] & 0xFF)
                | ((bytes[offset + 1] & 0xFF) << 8)
                | ((bytes[offset + 2] & 0xFF) << 16)
                | ((bytes[offset + 3] & 0xFF) << 24))
                : (((bytes[offset] & 0xFF) << 24)
                | ((bytes[offset + 1] & 0xFF) << 16)
                | ((bytes[offset + 2] & 0xFF) << 8)
                | (bytes[offset + 3] & 0xFF));
    }
}
