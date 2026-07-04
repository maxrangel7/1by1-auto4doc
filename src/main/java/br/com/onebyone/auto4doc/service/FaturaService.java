package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.EmpresaFilter;
import br.com.onebyone.auto4doc.db.model.UpdateFaturaDTO;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.*;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.model.transformation.*;
import br.com.onebyone.auto4doc.model.transformation.FaturaEntityToFaturaDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.mail.MessagingException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class FaturaService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
    private final UploadRepository uploadRepository;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final FornecedorService fornecedorService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final FaturaEntityToFaturaResponseDTO faturaResponseTransformer = new FaturaEntityToFaturaResponseDTO();
    private final FaturaRepository faturaRepository;
    private final FaturaHistoricoService faturaHistoricoService;
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;
    private final UploadService uploadService;
    private final MensagemService mensagemService;

    public FaturaService(FaturaRepository faturaRepository,
                         UploadRepository uploadRepository,
                         SumarioRepository sumarioRepository,
                         EstabelecimentoService estabelecimentoService,
                         FornecedorService fornecedorService,
                         EmailSenderService emailSenderService,
                         UsuarioService usuarioService,
                         FaturaHistoricoService faturaHistoricoService,
                         DocumentService documentService,
                         AwsS3Config awsS3Config,
                         UploadService uploadService,
                         MensagemService mensagemService) {
        this.faturaRepository = faturaRepository;
        this.uploadRepository = uploadRepository;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.fornecedorService = fornecedorService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.faturaHistoricoService = faturaHistoricoService;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
    }

    public Page<FaturaDTO> search(FaturaFilter faturaFilter, Pageable pageable) {
        setFilterEstabelecimentos(faturaFilter);

        // Get paged data
        Page<FaturaEntity> faturaEntityPage = faturaRepository.search(faturaFilter, pageable);

        // Generate new list
        List<FaturaDTO> faturaDTOList = new ArrayList<>();
        FaturaDTO faturaDTO;
        for (FaturaEntity faturaEntity : faturaEntityPage.getContent()) {
            faturaDTO = new FaturaEntityToFaturaDTO().transform(faturaEntity);

            // Set cliente
            EstabelecimentoEntity estabelecimento =
                    estabelecimentoService.findById(faturaEntity.getEstabelecimento()).orElse(null);
            ClienteDTO clienteDTO = ClienteDTO
                    .builder()
                    .cpf_cnpj(faturaEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            faturaDTO.setCliente(clienteDTO);

            // Set beneficario
            AgenteEntity AgenteEntity = fornecedorService.findById(faturaEntity.getFornecedor()).orElse(null);
            FornecedorDTO fornecedorDTO =
                    FornecedorDTO
                            .builder()
                            .cpf_cnpj(faturaEntity.getFornecedor())
                            .nome(AgenteEntity != null ? AgenteEntity.getNome() : null)
                            .build();
            faturaDTO.setFornecedor(fornecedorDTO);

            faturaDTOList.add(faturaDTO);
        }

        // return new PageImpl
        return new PageImpl<>(faturaDTOList, pageable, faturaEntityPage.getTotalElements());
    }

    public List<FaturaEntity> search(FaturaFilter faturaFilter) {
        setFilterEstabelecimentos(faturaFilter);
        return faturaRepository.search(faturaFilter);
    }

    public FaturaDTOList integration(FaturaFilter faturaFilter) {
        setFilterEstabelecimentos(faturaFilter);
        List<FaturaEntity> faturaEntities = faturaRepository.search(faturaFilter);

        List<FaturaDTO> faturaDTOList = new ArrayList<>();

        for (FaturaEntity fatura : faturaEntities) {
            faturaDTOList.add(new FaturaEntityToFaturaDTO().transform(fatura));
        }
        return FaturaDTOList.builder().dtoList(faturaDTOList).build();
    }

    private void setFilterEstabelecimentos(FaturaFilter faturaFilter) {
        if (faturaFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(faturaFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            faturaFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(FaturaFilter faturaFilter) throws Exception {
        setFilterEstabelecimentos(faturaFilter);
        List<FaturaEntity> faturaEntityList = faturaRepository.search(faturaFilter);
        if (faturaEntityList.isEmpty()) {
            return null;
        }

        List<FaturaResponseDTO> faturaResponseDTOS = new ArrayList<>();

        for (FaturaEntity fatura : faturaEntityList) {
            faturaResponseDTOS.add(new FaturaEntityToFaturaResponseDTO().transform(fatura));
        }

        return new ExcelFileCreator().createLargeFile(faturaResponseDTOS,
                String.format("fatura_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(FaturaFilter faturaFilter) throws Exception {
        List<FaturaEntity> faturaEntityList = search(faturaFilter);

        if (faturaEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(faturaEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("fatura_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveFatura(FaturaEntity faturaEntity) {
        try {
            faturaRepository.save(faturaEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveFaturaHistorico(Long faturaId, String historico, String origem, LocalDateTime dhHistorico) {
        faturaHistoricoService.save(faturaId, historico, origem, dhHistorico);
    }

    public File getPdfFile(Long id) {
        Optional<FaturaEntity> faturaEntityOptional = this.faturaRepository.findById(id);
        if (faturaEntityOptional.isPresent()) {
            String filename = faturaEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.FATURA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + faturaEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<FaturaHistoricoEntity> optionalFaturaHistorico = this.faturaHistoricoService.findById(id);
        if (optionalFaturaHistorico.isPresent()) {
            String bucketname = null;
            Optional<FaturaEntity> optionalFaturaEntity = this.faturaRepository.findById(optionalFaturaHistorico.get().getFaturaId());
            if (optionalFaturaEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.FATURA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + optionalFaturaEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, null);
        }
        return null;
    }

    public String getXML(Long id) {
        String result = null;
        Optional<FaturaEntity> faturaEntityOptional = this.faturaRepository.findById(id);
        if (faturaEntityOptional.isPresent()) {
            FaturaDTO faturaDTO = new FaturaEntityToFaturaDTO().transform(faturaEntityOptional.get());
            result = faturaDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<FaturaEntity> faturaEntityOptional = this.faturaRepository.findById(id);
        if (faturaEntityOptional.isPresent()) {
            FaturaDTO faturaDTO = new FaturaEntityToFaturaDTO().transform(faturaEntityOptional.get());

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(faturaDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public FaturaDTO getFaturaDTO(Long id) {
        FaturaDTO result = null;
        Optional<FaturaEntity> faturaEntityOptional = this.faturaRepository.findById(id);
        if (faturaEntityOptional.isPresent()) {
            result = new FaturaEntityToFaturaDTO().transform(faturaEntityOptional.get());
        }
        return result;
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param faturaFilter {@link FaturaFilter}
     * @return arquivo zip com faturas
     */
    public File downloadFatura(FaturaFilter faturaFilter) {
        List<FaturaEntity> faturas;
        if (faturaFilter.getIds() != null) {
            faturas = this.faturaRepository.findByIdIn(faturaFilter.getIds());
        } else {
            faturas = this.search(faturaFilter);
        }
        if (faturas == null || faturas.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(faturas);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param faturaFilter {@link FaturaFilter}
     * @return arquivo zip com faturas
     */
    public File downloadFaturaXmls(FaturaFilter faturaFilter) {
        log.info("DownloadFaturaXmls: started - filter {}", faturaFilter.toString());
        List<FaturaEntity> faturas = this.search(faturaFilter);

        if (faturas == null || faturas.isEmpty()) return null;

        File file = new File(String.format("auto4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (FaturaEntity fatura : faturas) {
                uniqueList.add(fatura.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (FaturaEntity fatura : faturas) {
                String xmlFilename= fatura.getEstabelecimento() + "/fatura-" + fatura.getFornecedor() + "-" + fatura.getNumeroFatura().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                xmlString = new FaturaEntityToFaturaDTO().transform(fatura).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadFaturaXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<FaturaEntity> faturas) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (FaturaEntity fatura : faturas) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.FATURA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + fatura.getEstabelecimento();
            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(fatura.getCaminhoPDF());

            filesHashMap.put(bucketName, fileList);
        }
        return filesHashMap;
    }

    public Page<SumarioEntity> apuracao(EmpresaFilter empresaFilter, Pageable pageable) {
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        String empresa = empresaFilter.getEmpresa();
        String estabelecimento = empresaFilter.getEstabelecimento();
        String periodoRecDe = empresaFilter.getPeriodoRecDe().format(dateTimeFormatter);
        String periodoRecAte;
        if (empresaFilter.getPeriodoRecAte() == null) {
            periodoRecAte = LocalDate.now().format(dateTimeFormatter);
        } else {
            periodoRecAte = empresaFilter.getPeriodoRecAte().format(dateTimeFormatter);
        }

        if (estabelecimento != null) {
            return sumarioRepository.porEstabelecimento(estabelecimento, periodoRecDe, periodoRecAte, pageable);
        } else if (empresa != null) {
            List<EstabelecimentoEntity> estabelecimentoEntities = estabelecimentoService.getEstabelecimentos(empresa);

            List<String> listEstabelecimentos = new ArrayList<>();
            estabelecimentoEntities.forEach(
                    estabelecimentoEntity -> listEstabelecimentos.add(estabelecimentoEntity.getId()));
            return sumarioRepository.porEmpresa(listEstabelecimentos, periodoRecDe, periodoRecAte, pageable);
        } else {
            return sumarioRepository.porPeriodo(periodoRecDe, periodoRecAte, pageable);
        }
    }

    public File exportApuracaoExcel(EmpresaFilter empresaFilter) throws Exception {
        Page<SumarioEntity> sumarioPage = apuracao(empresaFilter, Pageable.unpaged());

        if (sumarioPage.getContent().isEmpty()) {
            return null;
        }
        return new ExcelFileCreator().createFile(sumarioPage.getContent(),
                String.format("sumario_%s.xlsx", dateFormat.format(new Date())));
    }

    public FaturaEntity findById(Long id) {
        return this.faturaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public FaturaEntity findByUploadId(UUID id) {
        return this.faturaRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(FaturaEntity faturaEntity, UpdateFaturaDTO faturaToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (faturaToUpdate.getStatus() != null) {
            faturaEntity.setStatus(UploadStatus.valueOf(faturaToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (faturaToUpdate.getMensagem() != null && faturaToUpdate.getMensagem().getCodigo() != null && (!faturaToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(faturaToUpdate.getMensagem().getCodigo());
            if (this.notEqual(faturaEntity.getMensagem(), mensagemEntity)) {
                faturaEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (faturaToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            faturaEntity.setMensagem(null);
        }

        // 3. Campos básicos

        if (faturaToUpdate.getIndIntegrado() != null) {
            faturaEntity.setIndIntegrado(faturaToUpdate.getIndIntegrado());
        } else {
            faturaEntity.setIndIntegrado("S");
        }

        if (faturaToUpdate.getIndBaixado() != null) {
            faturaEntity.setIndBaixado(faturaToUpdate.getIndBaixado());
        }

        // Conversões de campos numéricos
        try {
            if (faturaToUpdate.getValorTotal() != null)
                faturaEntity.setValorTotal(Double.parseDouble(faturaToUpdate.getValorTotal()));
            if (faturaToUpdate.getValorDesconto() != null)
                faturaEntity.setDesconto(Double.parseDouble(faturaToUpdate.getValorDesconto()));
            if (faturaToUpdate.getValorBruto() != null)
                faturaEntity.setValorBruto(Double.parseDouble(faturaToUpdate.getValorBruto()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = faturaEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(faturaEntity.getStatus());
            upload.setMensagem(faturaEntity.getMensagem());

            if (faturaEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (faturaEntity.getStatus().name().equals("REJECTED")) {
                if (faturaEntity.getMensagem() != null) {
                    upload.setEditable(!faturaEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(faturaEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da fatura";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("fatura", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("cliente", upload.getCliente().getNome());
                        templateModel.put("cliente_cnpj", upload.getCliente().getId());
                        templateModel.put("status", upload.getSituacao().getLabel());
                        templateModel.put("observacao", upload.getObservacao());

                        emailSenderService.sendMessageUsingThymeleafTemplate(
                                upload.getUsuario().getEmail(),
                                subject, "notificacao-fatura", templateModel);
                    }
                }
            }

            uploadService.saveUploadData(upload);
        }

        // 7. Persiste fatura
        this.saveFatura(faturaEntity);

        // 8. Historico
        this.saveFaturaHistorico(
                faturaEntity.getId(),
                "Alteração do status",
                "Integração",
                LocalDateTime.now()
        );
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     */
    public boolean updateStatusByWorksheet(MultipartFile fileToUpload, String userEmail) {
        UsuarioEntity usuario = usuarioService.findByEmail(userEmail);
        try {
            //Create Workbook instance holding reference to .xlsx file
            XSSFWorkbook workbook = new XSSFWorkbook(fileToUpload.getInputStream());

            //Get first/desired sheet from the workbook
            XSSFSheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
                if (row.getRowNum() > 0) {
                    // Row ID
                    Long id = (long) row.getCell(0).getNumericCellValue();

                    Optional<FaturaEntity> faturaEntityOptional = faturaRepository.findById(id);
                    if (faturaEntityOptional.isPresent()) {
                        FaturaEntity faturaEntity = faturaEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !faturaEntity.getStatus().equals(status)) {
                                faturaEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = faturaEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(faturaEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                faturaEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(faturaEntity.getIndBaixado(), indBaixado)) {
                                    faturaEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(faturaEntity.getIndIntegrado(), indIntegrado)) {
                                    faturaEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = faturaEntity.getUpload();
                                if (upload != null) {
                                    upload.setSituacao(faturaEntity.getStatus());
                                    upload.setMensagem(faturaEntity.getMensagem());
                                    if (faturaEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (faturaEntity.getStatus().name().equals("REJECTED")) {
                                        if (faturaEntity.getMensagem() != null) {
                                            upload.setEditable(!faturaEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(faturaEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da fatura";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("fatura", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("cliente", upload.getCliente().getNome());
                                                templateModel.put("cliente_cnpj", upload.getCliente().getId());
                                                templateModel.put("status", upload.getSituacao().getLabel());
                                                templateModel.put("observacao", upload.getObservacao());
                                                try {
                                                    emailSenderService.sendMessageUsingThymeleafTemplate(
                                                            upload.getUsuario().getEmail(),
                                                            subject, "notificacao-fatura", templateModel);
                                                } catch (MessagingException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        }

                                    }
                                    uploadService.saveUploadData(upload);
                                }
                                this.saveFatura(faturaEntity);
                                // Save invoice history
                                this.saveFaturaHistorico(
                                        faturaEntity.getId(),
                                        "Alteração via planilha",
                                        usuario.getNome(),
                                        LocalDateTime.now()
                                );
                            }
                        }
                    }
                }
            }
            return true;
        } catch (IOException e) {
            log.error(e.toString());
            return false;
        }
    }

    private String buildUploadMessage(FaturaEntity fatura) {
        String mensagem = null;
        if (fatura.getMensagem() != null) {
            mensagem = fatura.getMensagem().getCodigo() + " - " + fatura.getMensagem().getDescricao();
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        FaturaEntity fatura = findById(id);
        fatura.setIndBaixado("S");
        this.saveFatura(fatura);
        // Save invoice history
        this.saveFaturaHistorico(
                fatura.getId(),
                "Download do XML",
                "Integração",
                LocalDateTime.now()
        );
    }

    private boolean notEqual(Object obj1, Object obj2) {
        return !Objects.equals(obj1, obj2);
    }

    private String getValueWorksheetCell(Cell cell) {
        String result = null;
        if (cell != null && cell.getCellType() != CellType.BLANK) {
            if (cell.getCellType() == CellType.NUMERIC) {
                result = DateUtil.isCellDateFormatted(cell)
                        ? String.valueOf(cell.getLocalDateTimeCellValue())
                        : String.valueOf(cell.getNumericCellValue());
            } else if (cell.getCellType() == CellType.STRING) {
                result = cell.getStringCellValue();
            }
        }
        return result;
    }

    public Page<FaturaHistoricoEntity> getHistorico(Long  fatura_id, Pageable pageable) {
        return faturaHistoricoService.findByFaturaId(fatura_id, pageable);
    }
}
