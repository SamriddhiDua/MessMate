package com.messmate.menu;

import com.messmate.menu.service.LocalMenuExtractionService;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LocalMenuExtractionTest {
    @TempDir Path temp;
    @Test void readsDigitalPdfAndFlagsExtractedItemsForReview() throws Exception {
        Path file=temp.resolve("menu.pdf");
        try(PDDocument pdf=new PDDocument()) {
            PDPage page=new PDPage(); pdf.addPage(page);
            try(PDPageContentStream text=new PDPageContentStream(pdf,page)) {
                text.beginText(); text.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);
                text.newLineAtOffset(50,700); text.showText("Monday"); text.newLineAtOffset(0,-20);
                text.showText("Breakfast"); text.newLineAtOffset(0,-20); text.showText("Demo item"); text.endText();
            }
            pdf.save(file.toFile());
        }
        var result=new LocalMenuExtractionService("missing-ocr-command",10).extract(file,"application/pdf");
        assertEquals("PDFBOX_TEXT",result.provider()); assertTrue(result.originalText().contains("Demo item"));
        assertEquals(1,result.entries().getFirst().dayOfWeek()); assertEquals("BREAKFAST",result.entries().getFirst().mealType());
        assertTrue(result.entries().getFirst().uncertain());
    }
    @Test void reportsUnavailableLocalOcr() throws Exception {
        Path file=temp.resolve("menu.png"); ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",file.toFile());
        var error=assertThrows(IllegalStateException.class,()->new LocalMenuExtractionService(temp.resolve("missing-ocr").toString(),10).extract(file,"image/png"));
        assertTrue(error.getMessage().contains("OCR is unavailable"));
    }
}
