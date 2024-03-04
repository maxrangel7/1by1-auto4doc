package br.com.onebyone.auto4doc.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Builder
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Slf4j
public class ProtocolPdfGenerator {
    private final float POINTS_PER_INCH = 72;

    private String numero;
    private LocalDateTime dhEmissao;
    private String prestador;
    private String nfseNumero;
    private String nfseSerie;
    private LocalDateTime nfseDhEmissao;
    private String tomador;

    public ByteArrayOutputStream generatePdfInMemory() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PDDocument doc = new PDDocument();

        //PDPage page = new PDPage(PDRectangle.A5);
        PDPage page = new PDPage(
                new PDRectangle(5 * POINTS_PER_INCH, 5 * POINTS_PER_INCH));
        doc.addPage(page);

        try (PDPageContentStream contentStream = new PDPageContentStream(doc, page)) {
            PDFont pdfFont = PDType1Font.COURIER;
            float fontSize = 10;
            float leading = 1.5f * fontSize;

            PDRectangle mediabox = page.getMediaBox();
            float margin = 20;
            //float width = mediabox.getWidth() - 2*margin;
            float startX = mediabox.getLowerLeftX() + margin;
            float startY = mediabox.getUpperRightY() - margin;

            contentStream.beginText();
            contentStream.setFont(pdfFont, fontSize);
            contentStream.newLineAtOffset(startX, startY);

            String textNL = "Auto4Doc - Protocolo de recepção de NFS-e\n" +
                    "\n" +
                    "Numero: " + numero + "\n" +
                    "Data/hora: " + (dhEmissao == null ? "" : dhEmissao.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))) + "\n" +
                    "\n" +
                    "Dados do NFS-e\n" +
                    "Prestador: " + prestador + "\n" +
                    "Numero: " + nfseNumero + "\n" +
                    "Série: " + nfseSerie + "\n" +
                    "Emissão: " + (nfseDhEmissao == null ? "" : nfseDhEmissao.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))) + "\n" +
                    "Tomador: " + tomador +
                    "\n" +
                    "\n" +
                    "Esse protocolo apenas confirma a recepção do documento " +
                    "\n" +
                    "pelo Portal." +
                    "\n" +
                    "Acompanhe a evolução da situação do documento no painel.";

            for (String line : textNL.split("\n")) {
                contentStream.showText(line);
                contentStream.newLineAtOffset(0, -leading);
            }

            contentStream.endText();
        } catch (IOException e) {
            log.error(e.toString());
        }

        try {
            doc.save(baos);
            doc.close();
        } catch (IOException e) {
            log.error(e.toString());
        }

        return baos;
    }
}
