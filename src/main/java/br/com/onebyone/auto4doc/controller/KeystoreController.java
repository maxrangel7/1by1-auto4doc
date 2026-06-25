package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.repository.KeystoreFilter;
import br.com.onebyone.auto4doc.service.KeystoreService;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Api(value = "Keystore")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/keystore")
public class KeystoreController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private final KeystoreService keystoreService;
    private final AwsS3Config awsService;
    private UsuarioService usuarioService;

    @Autowired
    public KeystoreController(KeystoreService keystoreService, AwsS3Config awsService, UsuarioService usuarioService) {
        this.keystoreService = keystoreService;
        this.awsService = awsService;
        this.usuarioService = usuarioService;
    }

    @ApiOperation(
            value = "Lista keystores",
            notes = "Retorna todos os registros de keystores cadastrados."
    )
    @GetMapping
    public ResponseEntity<ResponseDTO> findAll() {
        List<KeystoreEntity> entities = keystoreService.findAll();
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(entities)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta keystore por empresa",
            notes = "Retorna o keystore associado à empresa informada."
    )
    @GetMapping("/{empresaId}")
    public ResponseEntity<ResponseDTO> findById(@PathVariable String empresaId) {
        Optional<KeystoreEntity> entity = keystoreService.findByEmpresa(empresaId);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(entity)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Lista certificados do keystore",
            notes = "Retorna os certificados encontrados no keystore da empresa informada, permitindo filtros por alias e status de expiração."
    )
    @GetMapping("/{empresaId}/info")
    public ResponseEntity<?> extractCertificates(@PathVariable String empresaId, @RequestParam(required = false) String alias,
                                                 @RequestParam(required = false) String expired,
                                                 Pageable pageable) {
        try {
            KeystoreFilter filter = new KeystoreFilter();
            filter.setAlias(alias);
            filter.setExpired(expired);
            Page<Map<String, String>> certificados = keystoreService.extractCertificatesFromS3(empresaId, pageable, filter);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(certificados)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(
            value = "Consulta certificado por alias",
            notes = "Retorna os detalhes de um certificado específico identificado pelo alias informado."
    )
    @GetMapping("/{empresaId}/certInfo/{alias}")
    public ResponseEntity<?> getCertificateByAlias(
            @PathVariable String empresaId,
            @PathVariable String alias
    ) {
        try {
            Map<String, String> certInfo = keystoreService.getCertificateByAlias(empresaId, alias);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(certInfo)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @ApiOperation(
            value = "Cadastra keystore",
            notes = "Cria um novo registro de keystore para uma empresa."
    )
    @PostMapping
    public ResponseEntity<KeystoreEntity> create(@RequestBody KeystoreEntity entity) {
        KeystoreEntity savedEntity = keystoreService.save(entity);
        return ResponseEntity.ok(savedEntity);
    }

    @ApiOperation(
            value = "Atualiza keystore",
            notes = "Atualiza os dados do keystore associado à empresa informada."
    )
    @PutMapping("/update")
    public ResponseEntity<KeystoreEntity> update(@PathVariable String empresaId, @RequestBody KeystoreEntity entity) {
        if (!keystoreService.existsById(empresaId)) {
            return ResponseEntity.notFound().build();
        }
        entity.setEmpresaId(empresaId);
        KeystoreEntity updatedEntity = keystoreService.save(entity);
        return ResponseEntity.ok(updatedEntity);
    }

    @ApiOperation(
            value = "Remove keystore",
            notes = "Remove o keystore informado do cadastro."
    )
    @DeleteMapping("/delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!keystoreService.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        keystoreService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @ApiOperation(
            value = "Realiza upload de arquivo JKS",
            notes = "Envia um arquivo JKS para armazenamento e gerenciamento de certificados digitais da empresa do usuário autenticado."
    )
    @PostMapping("/upload-jks")
    public ResponseEntity<?> uploadJks(
            Authentication authentication,
            @RequestParam("file") MultipartFile file,
            @RequestParam("fileName") String fileName,
            @RequestParam("password") String password,
            @RequestParam("diasAviso") Integer diasAviso,
            @RequestParam("emailsNotificacao") String emailsNotificacao
    ) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            UsuarioEntity usuarioLogado = (UsuarioEntity) authentication.getPrincipal();
            Integer usuarioId = usuarioLogado.getId();

            Optional<UsuarioEmpresaEstabelecimentoEntity> usuarioEmpresaOpt =
                    usuarioService.findByUsuarioId(usuarioId);

            if (usuarioEmpresaOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Usuário/empresa não encontrada para ID: " + usuarioId);
            }

            UsuarioEmpresaEstabelecimentoEntity usuarioEmpresa = usuarioEmpresaOpt.get();

            String empresaId = usuarioEmpresa.getEmpresaId();
            String bucketName = awsService.getBaseBucketName() + "/" + AwsS3Config.CERTIFICADOS_BUCKET + "/" + AwsS3Config.KEYSTORE_BUCKET + "/" + empresaId;


            if (!fileName.toLowerCase().endsWith(".jks")) {
                fileName = fileName + ".jks";
            }

            KeystoreEntity certificados = keystoreService.uploadJks(
                    empresaId,
                    bucketName,
                    fileName,
                    file.getBytes(),
                    password,
                    diasAviso,
                    emailsNotificacao
            );

            return ResponseEntity.ok(certificados);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
