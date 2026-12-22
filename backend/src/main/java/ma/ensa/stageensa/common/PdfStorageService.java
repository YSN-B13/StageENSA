package ma.ensa.stageensa.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.LinkOption;
import java.util.UUID;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;
import org.apache.pdfbox.pdfparser.PDFParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stockage sécurisé de fichiers PDF hors répertoire web public (NFR-02).
 * Vérifie la signature magique %PDF-, la taille maximale et empêche toute traversée de chemin.
 */
@Service
public class PdfStorageService {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private final Path rootDir;

    public PdfStorageService(@Value("${stageensa.upload.dir:./stageensa-uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storePdf(String subFolder, MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Le fichier PDF est obligatoire.");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("PDF_TOO_LARGE",
                    "La taille du PDF dépasse la limite autorisée (" + (maxBytes / (1024 * 1024)) + " Mo).");
        }
        String originalName = file.getOriginalFilename();
        if (originalName != null && (originalName.contains("/") || originalName.contains("\\")
                || originalName.length() > 150 || originalName.chars().anyMatch(Character::isISOControl))) {
            throw new BadRequestException("INVALID_FILENAME", "Le nom du fichier est invalide.");
        }
        validatePdfHeader(file);

        String safeFolder = sanitizeSubFolder(subFolder);
        Path targetDir = rootDir.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw new BadRequestException("INVALID_PATH", "Chemin de stockage invalide.");
        }

        String storedName = UUID.randomUUID() + ".pdf";
        Path targetFile = targetDir.resolve(storedName).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new BadRequestException("INVALID_PATH", "Nom de fichier invalide.");
        }

        try {
            Files.createDirectories(targetDir);
            if (!targetDir.toRealPath().startsWith(rootDir.toRealPath()) || Files.isSymbolicLink(targetDir)) {
                throw new IOException("Répertoire de stockage non autorisé.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile);
            }
            try (var source = new RandomAccessReadBufferedFile(targetFile);
                    PDDocument document = new PDFParser(source).parse(false)) {
                if (document.isEncrypted() || document.getNumberOfPages() < 1) {
                    throw new IOException("Document chiffré ou sans page");
                }
            } catch (IOException | IllegalArgumentException ex) {
                Files.deleteIfExists(targetFile);
                throw new BadRequestException("INVALID_PDF", "Le document doit être un PDF lisible et non chiffré.");
            }
            return safeFolder + "/" + storedName;
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible d'enregistrer le fichier PDF.", ex);
        }
    }

    public Resource loadPdf(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new ResourceNotFoundException("FILE_NOT_FOUND", "Document introuvable.");
        }
        Path resolved = rootDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(rootDir) || !Files.isRegularFile(resolved, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResourceNotFoundException("FILE_NOT_FOUND", "Document introuvable.");
        }
        try {
            if (!resolved.toRealPath().startsWith(rootDir.toRealPath())) {
                throw new IOException("Chemin de stockage non autorisé.");
            }
            return new UrlResource(resolved.toUri());
        } catch (IOException ex) {
            throw new ResourceNotFoundException("FILE_NOT_FOUND", "Document inaccessible.");
        }
    }

    public void deleteIfExists(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        Path resolved = rootDir.resolve(relativePath).normalize();
        if (resolved.startsWith(rootDir)) {
            try {
                Files.deleteIfExists(resolved);
            } catch (IOException ignored) {
                // Nettoyage best-effort
            }
        }
    }

    private void validatePdfHeader(MultipartFile file) {
        byte[] header = new byte[PDF_MAGIC.length];
        try (InputStream in = file.getInputStream()) {
            int read = in.read(header);
            if (read < PDF_MAGIC.length) {
                throw new BadRequestException("INVALID_PDF", "Le fichier n'est pas un document PDF valide.");
            }
            for (int i = 0; i < PDF_MAGIC.length; i++) {
                if (header[i] != PDF_MAGIC[i]) {
                    throw new BadRequestException("INVALID_PDF", "Le fichier n'est pas un document PDF valide.");
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("INVALID_PDF", "Impossible de lire le fichier PDF.");
        }
    }

    private String sanitizeSubFolder(String subFolder) {
        if (subFolder == null || !subFolder.matches("[a-zA-Z0-9_-]+")) {
            throw new BadRequestException("INVALID_FOLDER", "Dossier cible invalide.");
        }
        return subFolder;
    }
}
