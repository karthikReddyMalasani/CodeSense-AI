package com.codesense.ai.ingestion;

import com.codesense.repository.model.RepositoryFile;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class SourceHashService {
    public String compute(List<RepositoryFile> files) {
        StringBuilder input = new StringBuilder();
        files.stream()
            .filter(file -> !file.isBinary() && file.getContent() != null)
            .sorted(Comparator.comparing(RepositoryFile::getFilePath))
            .forEach(file -> {
                input.append(file.getFilePath()).append('\0');
                input.append(file.getContentHash() != null
                    ? file.getContentHash()
                    : DigestUtils.sha256Hex(file.getContent())).append('\0');
            });
        return DigestUtils.sha256Hex(input.toString());
    }
}
