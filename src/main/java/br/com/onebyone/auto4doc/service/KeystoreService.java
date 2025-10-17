package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.util.PasswordCryptoUtils;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectInputStream;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import br.com.onebyone.auto4doc.db.repository.KeystoreRepository;

import java.io.ByteArrayInputStream;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class KeystoreService {
    private KeystoreRepository keystoreRepository;
    private AwsS3Config awsS3Service;
    private KeystoreStorageService keystoreStorageService;

    @Autowired
    public KeystoreService(KeystoreRepository keystoreRepository, AwsS3Config awsS3Service, KeystoreStorageService keystoreStorageService) {
        this.keystoreRepository = keystoreRepository;
        this.awsS3Service = awsS3Service;
        this.keystoreStorageService = keystoreStorageService;
    }

    public List<KeystoreEntity> findAll() {
        return keystoreRepository.findAll();
    }

    public Optional<KeystoreEntity> findById(String empresaId) { return keystoreRepository.findById(empresaId); }

    public KeystoreEntity save(KeystoreEntity entity) {
        return keystoreRepository.save(entity);
    }

    public void deleteById(String empresaId) {
        keystoreRepository.deleteById(empresaId);
    }

    public boolean existsById(String empresaId) {
        return keystoreRepository.existsById(empresaId);
    }

    public Optional<KeystoreEntity> findByEmpresa(String empresaId) {
        return keystoreRepository.findByEmpresaId(empresaId);
    }

    public List<KeystoreEntity> findByNomeArquivo(String nomeArquivo) {
        return keystoreRepository.findByNomeArquivo(nomeArquivo);
    }

    public List<KeystoreEntity> findByUltimaAtualizacao(LocalDateTime dhUltimaAtualizacao) {
        return keystoreRepository.findByDhUltimaAtualizacao(dhUltimaAtualizacao);
    }

    private KeystoreEntity createBaseKeystoreEntity(MultipartFile file) {
        KeystoreEntity keystore = new KeystoreEntity();
        keystore.setNomeArquivo(file.getOriginalFilename());
        return keystore;
    }

    public KeystoreEntity uploadJks(
            String empresaId,
            String bucketName,
            String fileName,
            byte[] jksContent,
            String password
    ) throws Exception {

        // Encripta a senha antes de salvar
        String encryptedPassword = PasswordCryptoUtils.encryptPassword(password);

        // Faz upload para o S3
        keystoreStorageService.uploadJksFile(jksContent, bucketName, fileName);

        // Cria entidade e persiste
        KeystoreEntity keystoreEntity = new KeystoreEntity();
        keystoreEntity.setEmpresaId(empresaId);
        keystoreEntity.setNomeArquivo(fileName);
        keystoreEntity.setSenha(encryptedPassword);
        keystoreEntity.setCaminho("s3://" + bucketName + "/" + fileName);
        keystoreEntity.setDhUltimaAtualizacao(LocalDateTime.now());

        return keystoreRepository.save(keystoreEntity);
    }

    public List<Map<String, String>> extractCertificates(byte[] jksContent, String password) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("JKS");
        try (ByteArrayInputStream bais = new ByteArrayInputStream(jksContent)) {
            keyStore.load(bais, password.toCharArray());
        }

        List<Map<String, String>> certificadosInfo = new ArrayList<>();
        Enumeration<String> aliases = keyStore.aliases();

        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();

            if (keyStore.isKeyEntry(alias)) {
                // Se for uma KeyEntry, recupera a cadeia completa
                Certificate[] chain = keyStore.getCertificateChain(alias);

                if (chain != null) {
                    for (int i = 0; i < chain.length; i++) {
                        X509Certificate x509Cert = (X509Certificate) chain[i];
                        Map<String, String> info = new LinkedHashMap<>();
                        info.put("alias", alias + " (level " + i + ")");
                        info.put("subject", x509Cert.getSubjectDN().getName());
                        info.put("issuer", x509Cert.getIssuerDN().getName());
                        info.put("validFrom", x509Cert.getNotBefore().toString());
                        info.put("validTo", x509Cert.getNotAfter().toString());
                        info.put("expired", x509Cert.getNotAfter().before(new Date()) ? "SIM" : "NÃO");
                        info.put("serialNumber", x509Cert.getSerialNumber().toString(16));
                        info.put("type", x509Cert.getType().toString());
                        info.put("publicKey", x509Cert.getPublicKey().toString());
                        certificadosInfo.add(info);
                    }
                } else {
                    // Se não houver cadeia, pega apenas o certificado
                    X509Certificate cert = (X509Certificate) keyStore.getCertificate(alias);
                    Map<String, String> info = new LinkedHashMap<>();
                    info.put("alias", alias);
                    info.put("subject", cert.getSubjectDN().getName());
                    info.put("issuer", cert.getIssuerDN().getName());
                    info.put("validFrom", cert.getNotBefore().toString());
                    info.put("validTo", cert.getNotAfter().toString());
                    info.put("expired", cert.getNotAfter().before(new Date()) ? "SIM" : "NÃO");
                    info.put("serialNumber", cert.getSerialNumber().toString(16));
                    info.put("type", cert.getType().toString());
                    info.put("publicKey", cert.getPublicKey().toString());
                    certificadosInfo.add(info);
                }
            } else if (keyStore.isCertificateEntry(alias)) {
                // Apenas certificado isolado
                X509Certificate cert = (X509Certificate) keyStore.getCertificate(alias);
                Map<String, String> info = new LinkedHashMap<>();
                info.put("alias", alias);
                info.put("subject", cert.getSubjectDN().getName());
                info.put("issuer", cert.getIssuerDN().getName());
                info.put("validFrom", cert.getNotBefore().toString());
                info.put("validTo", cert.getNotAfter().toString());
                info.put("expired", cert.getNotAfter().before(new Date()) ? "SIM" : "NÃO");
                info.put("serialNumber", cert.getSerialNumber().toString(16));
                info.put("type", cert.getType().toString());
                info.put("publicKey", cert.getPublicKey().toString());
                certificadosInfo.add(info);
            }
        }

        return certificadosInfo;
    }


    public Page<Map<String, String>> extractCertificatesFromS3(String empresaId, Pageable pageable) throws Exception {
        // 1. Buscar a entidade no banco
        KeystoreEntity entity = keystoreRepository.findByEmpresaId(empresaId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Arquivo não encontrado no banco: " + empresaId));

        String fileName = entity.getNomeArquivo();
        String encryptedPassword = entity.getSenha();
        String decryptedPassword = PasswordCryptoUtils.decryptPassword(encryptedPassword);

        // 2. Baixar o arquivo JKS do S3
        S3Object s3Object = awsS3Service.amazonS3().getObject(awsS3Service.getBaseBucketName(), fileName);
        byte[] jksContent;
        try (S3ObjectInputStream s3is = s3Object.getObjectContent()) {
            jksContent = IOUtils.toByteArray(s3is);
        }

        List<Map<String, String>> allCerts = extractCertificates(jksContent, decryptedPassword);

        // 4. Aplicar a paginação manualmente
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allCerts.size());
        List<Map<String, String>> pageContent = allCerts.subList(start, end);

        // 5. Retornar a Page
        return new PageImpl<>(pageContent, pageable, allCerts.size());
    }

    public Map<String, String> getCertificateByAlias(String empresaId, String aliasFilter) throws Exception {
        // 1. Recupera os dados do KeystoreEntity
        KeystoreEntity entity = keystoreRepository.findById(empresaId)
                .orElseThrow(() -> new RuntimeException("Keystore não encontrado para empresaId: " + empresaId));

        // 2. Baixa o JKS do S3
        String fileName = entity.getNomeArquivo();
        S3Object s3Object = awsS3Service.amazonS3().getObject(awsS3Service.getBaseBucketName(), fileName);
        byte[] jksContent;
        try (S3ObjectInputStream s3is = s3Object.getObjectContent()) {
            jksContent = IOUtils.toByteArray(s3is);
        }

        // 3. Carrega o JKS
        KeyStore keyStore = KeyStore.getInstance("JKS");
        String encryptedPassword = entity.getSenha();
        String decryptedPassword = PasswordCryptoUtils.decryptPassword(encryptedPassword);
        try (ByteArrayInputStream bais = new ByteArrayInputStream(jksContent)) {
            keyStore.load(bais, decryptedPassword.toCharArray()); // assumindo que você armazenou o password encriptado/decifrado
        }

        // 4. Busca o certificado pelo alias
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();
            if (aliasFilter == null || alias.toLowerCase().contains(aliasFilter.toLowerCase())) {
                Certificate cert = keyStore.getCertificate(alias);
                if (cert instanceof X509Certificate) {
                    X509Certificate x509Cert = (X509Certificate) cert;
                    Map<String, String> info = new LinkedHashMap<>();
                    info.put("alias", alias);
                    info.put("subject", x509Cert.getSubjectDN().getName());
                    info.put("issuer", x509Cert.getIssuerDN().getName());
                    info.put("validFrom", x509Cert.getNotBefore().toString());
                    info.put("validTo", x509Cert.getNotAfter().toString());
                    info.put("expired", x509Cert.getNotAfter().before(new Date()) ? "SIM" : "NÃO");
                    info.put("serialNumber", x509Cert.getSerialNumber().toString(16));
                    info.put("type", x509Cert.getType());
                    return info;
                }
            }
        }

        throw new RuntimeException("Nenhum certificado encontrado para alias: " + aliasFilter);
    }
}
