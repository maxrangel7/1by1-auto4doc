package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UploadService {

    private final UploadRepository uploadRepository;

    public UploadService(UploadRepository uploadRepository) {
        this.uploadRepository = uploadRepository;
    }

    public UploadEntity saveUploadData(UploadEntity upload) {
        return this.uploadRepository.save(upload);
    }

    public Optional<UploadEntity> findById(String processId) {
        return this.uploadRepository.findById(processId);
    }

    public Page<UploadEntity> findByUsuario(String usuario, Pageable pageable) {
        return this.uploadRepository.findByUsuario(usuario, pageable);
    }
}
