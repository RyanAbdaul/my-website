package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.FileStorage;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/** Files sent with a request or a message. */
@Component
@RequiredArgsConstructor
class ClientFiles {

    static final int MOST = 5;

    private final FileStorage storage;

    /** All of them or none: a refused file doesn't leave the ones before it behind. */
    List<RequestFile> store(List<MultipartFile> files) {
        if (files.size() > MOST) throw new BadRequestException("Send up to 5 files. Put more of them in one ZIP.");
        List<RequestFile> stored = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                var document = storage.storeDocument(file, "service-requests");
                stored.add(new RequestFile(document.key(), document.fileName(), document.size()));
            }
            return stored;
        } catch (RuntimeException refused) {
            stored.forEach(file -> storage.deletePrivate(file.key()));
            throw refused;
        }
    }

    /** Always a download: a stranger's HTML file must never open as a page of this site. */
    ResponseEntity<Resource> download(List<RequestFile> files, int index) {
        if (index < 0 || index >= files.size()) throw new NotFoundException("File not found.");
        RequestFile file = files.get(index);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.name()).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(storage.loadPrivate(file.key()));
    }
}
