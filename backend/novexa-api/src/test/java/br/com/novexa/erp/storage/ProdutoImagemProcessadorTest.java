package br.com.novexa.erp.storage;

import br.com.novexa.erp.exception.ProdutoInvalidoException;
import br.com.novexa.erp.support.ImagemWebpTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProdutoImagemProcessadorTest {

    private ProdutoImagemProcessador processador;

    @BeforeEach
    void configurar() {
        processador = new ProdutoImagemProcessador();
    }

    @Test
    void preservaWebpValidoNoFastPathSemRecodificar() {
        byte[] webpOriginal = ImagemWebpTeste.bytes();
        var arquivo = new MockMultipartFile("arquivo", "produto.webp", "image/webp", webpOriginal);

        byte[] resultado = processador.prepararWebpParaArmazenamento(arquivo);

        assertThat(resultado).isEqualTo(webpOriginal);
    }

    @Test
    void converteJpegValidoParaWebpRiffValido() throws Exception {
        byte[] jpeg = criarImagemBytes(320, 240, BufferedImage.TYPE_INT_RGB, "jpg", new Color(40, 120, 200));
        var arquivo = new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", jpeg);

        byte[] webp = processador.prepararWebpParaArmazenamento(arquivo);

        assertThat(processador.detectarFormatoPorAssinatura(webp)).isEqualTo(ProdutoImagemProcessador.FormatoImagem.WEBP);
        assertThat(webp.length).isLessThanOrEqualTo(ProdutoImagemProcessador.LIMITE_ARMAZENAMENTO_WEBP_BYTES);
        BufferedImage decodificada = ImageIO.read(new ByteArrayInputStream(webp));
        assertThat(decodificada).isNotNull();
        assertThat(decodificada.getWidth()).isEqualTo(320);
        assertThat(decodificada.getHeight()).isEqualTo(240);
    }

    @Test
    void convertePngTransparentePreservandoCanalAlpha() throws Exception {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, 64, 64);
        g.setColor(new Color(220, 30, 30, 255));
        g.fillRect(16, 16, 32, 32);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);

        var arquivo = new MockMultipartFile("arquivo", "transparente.png", "image/png", out.toByteArray());
        byte[] webp = processador.prepararWebpParaArmazenamento(arquivo);

        assertThat(processador.detectarFormatoPorAssinatura(webp)).isEqualTo(ProdutoImagemProcessador.FormatoImagem.WEBP);
        BufferedImage decodificada = ImageIO.read(new ByteArrayInputStream(webp));
        assertThat(decodificada).isNotNull();
        assertThat(decodificada.getColorModel().hasAlpha()).isTrue();
        int alphaCanto = (decodificada.getRGB(2, 2) >>> 24) & 0xFF;
        int alphaCentro = (decodificada.getRGB(32, 32) >>> 24) & 0xFF;
        assertThat(alphaCanto).isLessThan(15);
        assertThat(alphaCentro).isGreaterThan(240);
    }

    @Test
    void redimensionaProporcionalmenteImagemDeAltaResolucaoSemDistorcao() throws Exception {
        byte[] jpegGrande = criarImagemBytes(2400, 1200, BufferedImage.TYPE_INT_RGB, "jpg", new Color(90, 140, 60));
        var arquivo = new MockMultipartFile("arquivo", "camera.jpeg", "image/jpeg", jpegGrande);

        byte[] webp = processador.prepararWebpParaArmazenamento(arquivo);
        BufferedImage decodificada = ImageIO.read(new ByteArrayInputStream(webp));

        assertThat(decodificada.getWidth()).isEqualTo(1600);
        assertThat(decodificada.getHeight()).isEqualTo(800);
    }

    @Test
    void aplicaRotacaoExifQuandoJpegDeCelularPossuiOrientation6() throws Exception {
        BufferedImage img = new BufferedImage(120, 60, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 120, 60);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        byte[] jpegComExif6 = injetarExifOrientation(out.toByteArray(), 6);

        assertThat(processador.extrairOrientacaoExifJpeg(jpegComExif6)).isEqualTo(6);

        var arquivo = new MockMultipartFile("arquivo", "iphone.jpg", "image/jpeg", jpegComExif6);
        byte[] webp = processador.prepararWebpParaArmazenamento(arquivo);
        BufferedImage decodificada = ImageIO.read(new ByteArrayInputStream(webp));

        // Orientação 6 (90° CW) inverte 120x60 para 60x120:
        assertThat(decodificada.getWidth()).isEqualTo(60);
        assertThat(decodificada.getHeight()).isEqualTo(120);
    }

    @Test
    void aceitaJpegOuPngAcimaDe2MbDesdeQueWebpFinalFiqueAbaixoDe2Mb() throws Exception {
        // Cria um PNG sintético com ruído determinístico que passa de 2 MB no formato original,
        // mas que após redimensionamento/compressão WebP fica bem abaixo de 2 MB.
        BufferedImage img = new BufferedImage(1400, 1400, BufferedImage.TYPE_INT_RGB);
        int seed = 1337;
        for (int y = 0; y < 1400; y++) {
            for (int x = 0; x < 1400; x++) {
                seed = (seed * 1103515245 + 12345) & 0x7fffffff;
                img.setRGB(x, y, seed);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        byte[] pngAcimaDe2Mb = out.toByteArray();
        assertThat(pngAcimaDe2Mb.length).isGreaterThan(2 * 1024 * 1024);

        var arquivo = new MockMultipartFile("arquivo", "grande.png", "image/png", pngAcimaDe2Mb);
        byte[] webp = processador.prepararWebpParaArmazenamento(arquivo);

        assertThat(processador.detectarFormatoPorAssinatura(webp)).isEqualTo(ProdutoImagemProcessador.FormatoImagem.WEBP);
        assertThat(webp.length).isLessThanOrEqualTo(ProdutoImagemProcessador.LIMITE_ARMAZENAMENTO_WEBP_BYTES);
    }

    @Test
    void rejeitaBombaDeDescompressaoPngPorCabecalhoSemAlocarPixelFlood() {
        // Cabeçalho PNG forjado declarando 20000 x 20000 pixels (400 MP > 25 MP limite) com apenas algumas dezenas de bytes
        byte[] pngBomb = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 'I', 'H', 'D', 'R',
                0x00, 0x00, 0x4E, 0x20, // width = 20000
                0x00, 0x00, 0x4E, 0x20, // height = 20000
                0x08, 0x02, 0x00, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00
        };
        var arquivo = new MockMultipartFile("arquivo", "bomb.png", "image/png", pngBomb);

        assertThatThrownBy(() -> processador.prepararWebpParaArmazenamento(arquivo))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessageContaining("dimensões");
    }

    @Test
    void rejeitaArquivoComMimeForjadoOuFormatoNaoSuportado() {
        var textoComMimeJpeg = new MockMultipartFile("arquivo", "falso.jpg", "image/jpeg", new byte[]{1, 2, 3, 4, 5});
        assertThatThrownBy(() -> processador.prepararWebpParaArmazenamento(textoComMimeJpeg))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessageContaining("não corresponde a uma imagem");

        var webpForjado = new MockMultipartFile("arquivo", "falso.webp", "image/webp", new byte[]{1, 2, 3, 4});
        assertThatThrownBy(() -> processador.prepararWebpParaArmazenamento(webpForjado))
                .isInstanceOf(ProdutoInvalidoException.class)
                .hasMessage("O conteúdo do arquivo não corresponde a uma imagem WebP.");
    }

    private static byte[] criarImagemBytes(int largura, int altura, int tipo, String formato, Color cor) throws Exception {
        BufferedImage img = new BufferedImage(largura, altura, tipo);
        Graphics2D g = img.createGraphics();
        g.setColor(cor);
        g.fillRect(0, 0, largura, altura);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, formato, out);
        return out.toByteArray();
    }

    private static byte[] injetarExifOrientation(byte[] jpeg, int orientacao) {
        ByteBuffer app1 = ByteBuffer.allocate(36).order(ByteOrder.BIG_ENDIAN);
        app1.put((byte) 0xFF).put((byte) 0xE1);
        app1.putShort((short) 34); // length = 36 - 2
        app1.put(new byte[]{'E', 'x', 'i', 'f', 0, 0});
        // TIFF header (big-endian MM)
        app1.put(new byte[]{'M', 'M'});
        app1.putShort((short) 0x002A);
        app1.putInt(8); // offset to IFD0
        app1.putShort((short) 1); // 1 entry
        app1.putShort((short) 0x0112); // Orientation tag
        app1.putShort((short) 3); // SHORT
        app1.putInt(1); // count = 1
        app1.putShort((short) orientacao);
        app1.putShort((short) 0);
        app1.putInt(0); // next IFD

        byte[] app1Bytes = app1.array();
        byte[] resultado = new byte[jpeg.length + app1Bytes.length];
        resultado[0] = jpeg[0];
        resultado[1] = jpeg[1];
        System.arraycopy(app1Bytes, 0, resultado, 2, app1Bytes.length);
        System.arraycopy(jpeg, 2, resultado, 2 + app1Bytes.length, jpeg.length - 2);
        return resultado;
    }
}
