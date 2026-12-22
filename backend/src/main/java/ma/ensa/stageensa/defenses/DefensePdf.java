package ma.ensa.stageensa.defenses;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import ma.ensa.stageensa.offers.OfferService;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class DefensePdf {
    private final Path fontPath;

    DefensePdf(@Value("${stageensa.pdf.font:C:/Windows/Fonts/arial.ttf}") String fontPath) {
        this.fontPath = Path.of(fontPath);
    }

    byte[] generate(DefenseRepository.Defense defense, DefenseRepository.Stage stage, DefenseRepository.Room room,
            List<DefenseRepository.Juror> jury, DefensePolicy.Result result, int version, java.math.BigDecimal tutor) {
        var formatted = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(OfferService.MOROCCO);
        var lines = new ArrayList<>(List.of("ENSA Khouribga", "Procès-verbal de soutenance PFE",
                "Modèle provisoire de démonstration", "Soutenance " + defense.id() + " — Version " + version, "",
                "Étudiant : " + stage.name(), "Créneau : " + formatted.format(defense.start()),
                "Salle : " + room.code(), "", "Notes du jury"));
        jury.forEach(j -> lines.add(j.role() + " · " + j.name() + " · " + j.note() + "/20"));
        lines.addAll(List.of("", "Moyenne du jury : " + result.juryAverage() + "/20",
                "Note du tuteur : " + tutor + "/20", "Note finale : " + result.finalGrade() + "/20",
                "Décision : " + (result.admitted() ? "Admis — " + result.mention().replace('_', ' ') : "Non admis")));
        try (var document = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            PDFont font = Files.isRegularFile(fontPath) ? PDType0Font.load(document, fontPath.toFile())
                    : new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            document.getDocumentInformation().setTitle("PV " + defense.id() + " v" + version);
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (var out = new PDPageContentStream(document, page)) {
                out.beginText();
                out.setFont(font, 11);
                out.setLeading(18);
                out.newLineAtOffset(48, 786);
                for (var line : lines) {
                    printLine(out, font, line);
                    out.newLine();
                }
                out.endText();
            }
            document.save(bytes);
            return bytes.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Le procès-verbal PDF n’a pas pu être produit.", ex);
        }
    }

    private static void printLine(PDPageContentStream out, PDFont font, String line) throws IOException {
        var visible = new StringBuilder();
        var width = 0f;
        for (int offset=0; offset<line.length();) {
            int code = line.codePointAt(offset);
            offset += Character.charCount(code);
            String character = new String(Character.toChars(code));
            float next;
            try {
                next = font.getStringWidth(character);
            } catch (IllegalArgumentException ex) {
                character = "?";
                next = font.getStringWidth(character);
            }
            if ((width + next) * .011f > PDRectangle.A4.getWidth() - 96) {
                out.showText(visible.toString());
                out.newLine();
                visible.setLength(0);
                width = 0;
            }
            visible.append(character);
            width += next;
        }
        out.showText(visible.toString());
    }
}
