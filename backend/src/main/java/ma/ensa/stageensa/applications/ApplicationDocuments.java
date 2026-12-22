package ma.ensa.stageensa.applications;

import ma.ensa.stageensa.common.PdfStorageService;
import ma.ensa.stageensa.parameters.ParametreService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Component
class ApplicationDocuments {
    private final PdfStorageService storage;
    private final ParametreService parameters;

    ApplicationDocuments(PdfStorageService storage, ParametreService parameters) {
        this.storage = storage;
        this.parameters = parameters;
    }

    Application.Document store(MultipartFile file, boolean cv) {
        long maxMb = parameters.getLongValue(cv ? "CV_TAILLE_MAX_MO" : "LETTRE_MOTIVATION_MAX_MO", 5);
        String path = storage.storePdf(cv ? "candidatures-cv" : "candidatures-lettres", file, maxMb * 1024 * 1024);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) storage.deleteIfExists(path);
            }
        });
        String name = file.getOriginalFilename();
        return new Application.Document(path, name == null || name.isBlank()
                ? (cv ? "cv.pdf" : "lettre.pdf") : name);
    }

    Resource load(String path) {
        return storage.loadPdf(path);
    }
}
