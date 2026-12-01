package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import org.librepdf.openpdf.fonts.Liberation;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

@Service
public class CertificadoPdfService {
    private static final Color VERDE = new Color(19, 86, 64);
    private final InscricaoService inscricoes;

    public CertificadoPdfService(InscricaoService inscricoes) {
        this.inscricoes = inscricoes;
    }

    public byte[] emitir(String email, long eventoId) throws IOException {
        Certificado certificado = inscricoes.certificado(email, eventoId);
        Font corpo = Liberation.SANS.create(14);
        Font nome = Liberation.SERIF_BOLD.create(26);
        Font destaque = Liberation.SANS_BOLD.create(16);
        destaque.setColor(VERDE);
        String participante = textoRepresentavel(certificado.nomeParticipante(), nome);
        String evento = textoRepresentavel(certificado.tituloEvento(), destaque);
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document pagina = new Document(PageSize.A4.rotate(), 72, 72, 58, 50);
        PdfWriter writer = PdfWriter.getInstance(pagina, saida);
        pagina.addTitle("Certificado de participação — EventIF");
        pagina.addAuthor("EventIF");
        pagina.open();
        try {
            PdfContentByte fundo = writer.getDirectContentUnder();
            fundo.setColorStroke(VERDE);
            fundo.setLineWidth(1.5f);
            fundo.rectangle(26, 26, pagina.getPageSize().getWidth() - 52, pagina.getPageSize().getHeight() - 52);
            fundo.stroke();
            linha(pagina, "EventIF", destaque, 0);
            linha(pagina, "Certificado de participação", Liberation.SERIF.create(36), 24);
            linha(pagina, "Certificamos que", corpo, 20);
            linha(pagina, participante, nome, 8);
            linha(pagina, "participou das atividades do evento", corpo, 12);
            linha(pagina, evento, destaque, 6);
            linha(pagina, "Carga horária total com presença confirmada: " + certificado.cargaHorariaTotal() + " h.", corpo, 16);
        } finally {
            pagina.close();
        }
        return saida.toByteArray();
    }

    private static String textoRepresentavel(String texto, Font fonte) {
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFC).replaceAll("(?U)\\s+", " ").strip();
        if (!normalizado.codePoints().allMatch(fonte.getBaseFont()::charExists)) {
            throw new RegraNegocioException("A fonte do PDF não cobre todos os caracteres deste certificado. Abra a página do certificado e escolha Imprimir para salvar o nome completo em PDF.");
        }
        return normalizado;
    }

    private static void linha(Document documento, String texto, Font fonte, float espacoAntes) {
        Paragraph bloco = new Paragraph(texto, fonte);
        bloco.setAlignment(Element.ALIGN_CENTER);
        bloco.setLeading(fonte.getSize() * 1.16f);
        bloco.setSpacingBefore(espacoAntes);
        documento.add(bloco);
    }
}
