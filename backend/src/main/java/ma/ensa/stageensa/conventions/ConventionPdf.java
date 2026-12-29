package ma.ensa.stageensa.conventions;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;
import ma.ensa.stageensa.offers.OfferService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class ConventionPdf {
    private static final float MARGIN = 48;
    private static final float FONT_SIZE = 11;
    private static final float LINE_HEIGHT = 16;
    private static final int BODY_LINES = 41;
    private final Path fontPath;

    ConventionPdf(@Value("${stageensa.pdf.font:C:/Windows/Fonts/arial.ttf}") String fontPath) {
        this.fontPath = Path.of(fontPath);
    }

    byte[] generate(ConventionDtos.View view) {
        return generate(view, 1);
    }

    byte[] generate(ConventionDtos.View view, int revision) {
        try (var document = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            PDFont font = Files.isRegularFile(fontPath) ? PDType0Font.load(document, fontPath.toFile())
                    : new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            document.getDocumentInformation().setTitle("Convention " + view.numero());
            var data = view.dossier();
            var lines = new ArrayList<String>();
            for (String paragraph : List.of(
                    "Étudiant : " + view.etudiant() + " · " + view.numeroEtudiant(),
                    "Filière : " + view.filiere() + " · " + view.anneeUniversitaire(),
                    "Entreprise : " + view.entreprise(),
                    "Tuteur professionnel : " + view.tuteur().nom() + " · " + view.tuteur().fonction() + " · " + view.tuteur().email(),
                    "Encadrant pédagogique : " + (view.encadrant() == null ? "À désigner avant signature" : view.encadrant()),
                    "Type de stage : " + view.typeOffre(),
                    "Période : " + data.dateDebut() + " au " + data.dateFin(),
                    data.gratificationPrevue() ? "Gratification mensuelle : " + data.montantMensuel().toPlainString() + " MAD"
                            : "Gratification : aucune",
                    "", "Sujet : " + data.sujet(), "", "Missions :", data.missions(), "",
                    "Le stage est réalisé dans le cadre de la formation. Les parties conviennent du suivi pédagogique et professionnel pendant la période indiquée.",
                    "", "Signatures à recueillir :", "", "Étudiant : _____________________    Entreprise : _____________________",
                    "", "Établissement : _____________________")) {
                lines.addAll(wrap(paragraph, font));
            }
            int total = Math.ceilDiv(lines.size(), BODY_LINES);
            for (int pageNumber = 0; pageNumber < total; pageNumber++) {
                var page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (var content = new PDPageContentStream(document, page)) {
                    line(content, font, 16, 785, "ENSA Khouribga");
                    line(content, font, 13, 760, "Convention de stage · " + view.numero());
                    line(content, font, 10, 739, "Modèle provisoire de démonstration · Version " + revision);
                    int offset = pageNumber * BODY_LINES;
                    for (int row = 0; row < Math.min(BODY_LINES, lines.size() - offset); row++) {
                        line(content, font, FONT_SIZE, 707 - row * LINE_HEIGHT, lines.get(offset + row));
                    }
                    line(content, font, 9, 39, "StageENSA · " + view.numero() + " · Page " + (pageNumber + 1) + "/" + total);
                }
            }
            document.save(bytes);
            return bytes.toByteArray();
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Impossible de produire le PDF de la convention.", ex);
        }
    }

    byte[] approved(byte[] original, String number, int revision, String hash, List<ConventionApprovalService.Proof> proofs) {
        try (var document = Loader.loadPDF(original); var output = new ByteArrayOutputStream()) {
            PDFont font = Files.isRegularFile(fontPath) ? PDType0Font.load(document, fontPath.toFile())
                    : new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (var content = new PDPageContentStream(document, page)) {
                line(content, font, 16, 785, "Approbations électroniques internes");
                var paragraphs = new ArrayList<>(List.of("Convention " + number + " · Version " + revision,
                        "Empreinte SHA-256 du PDF approuvé", hash, ""));
                var date = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss XXX").withZone(OfferService.MOROCCO);
                for (var proof : proofs) {
                    String role = switch (proof.role()) {
                        case ETUDIANT -> "Étudiant";
                        case ENTREPRISE -> "Entreprise";
                        case COORDINATEUR -> "Coordinateur";
                        case ENSEIGNANT -> throw new IllegalStateException("Rôle non signataire.");
                    };
                    paragraphs.add(role + " · " + proof.identite() + " · Compte " + proof.compteId());
                    paragraphs.add(date.format(proof.signeeLe()) + " · Consentement explicite enregistré");
                    paragraphs.add("");
                }
                int row = 0;
                for (String paragraph : paragraphs) {
                    for (String wrapped : wrap(paragraph, font)) {
                        line(content, font, FONT_SIZE, 746 - row++ * LINE_HEIGHT, wrapped);
                    }
                }
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Impossible de produire le récapitulatif des approbations.", ex);
        }
    }

    private static List<String> wrap(String paragraph, PDFont font) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String source : paragraph.split("\\R", -1)) {
            StringBuilder current = new StringBuilder();
            float width = 0;
            int breakAt = -1;
            float max = PDRectangle.A4.getWidth() - 2 * MARGIN;
            for (int pos = 0; pos < source.length();) {
                int code = source.codePointAt(pos);
                pos += Character.charCount(code);
                if (Character.isISOControl(code)) code = ' ';
                String letter = Character.toString(code);
                float advance = font.getStringWidth(letter) * FONT_SIZE / 1000;
                if (width + advance > max && !current.isEmpty()) {
                    if (breakAt >= 0) {
                        lines.add(current.substring(0, breakAt));
                        current.delete(0, breakAt + 1);
                        width = font.getStringWidth(current.toString()) * FONT_SIZE / 1000;
                    } else {
                        lines.add(current.toString());
                        current.setLength(0);
                        width = 0;
                    }
                    breakAt = -1;
                }
                if (code == ' ') breakAt = current.length();
                current.append(letter);
                width += advance;
            }
            lines.add(current.toString());
        }
        return lines;
    }

    private static void line(PDPageContentStream content, PDFont font, float size, float y, String text) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(MARGIN, y);
        content.showText(text);
        content.endText();
    }
}
