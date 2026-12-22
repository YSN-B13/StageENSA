package ma.ensa.stageensa.common;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Component
public class TransactionalPdfStorage {
    private final PdfStorageService storage;

    public TransactionalPdfStorage(PdfStorageService storage) {
        this.storage = storage;
    }

    public String store(String folder, MultipartFile file, long maxBytes) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Transaction requise pour enregistrer un document.");
        }
        String path = storage.storePdf(folder, file, maxBytes);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.deleteIfExists(path);
            }
        });
        return path;
    }
}
