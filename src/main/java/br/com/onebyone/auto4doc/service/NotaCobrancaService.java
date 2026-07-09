package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.EmpresaFilter;
import br.com.onebyone.auto4doc.db.model.UpdateNotaCobrancaDTO;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.*;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.model.transformation.*;
import br.com.onebyone.auto4doc.model.transformation.NotaCobrancaEntityToNotaCobrancaDTO;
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
public class NotaCobrancaService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
    private final UploadRepository uploadRepository;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final FornecedorService fornecedorService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final NotaCobrancaEntityToNotaCobrancaResponseDTO notaCobrancaResponseTransformer = new NotaCobrancaEntityToNotaCobrancaResponseDTO();
    private final NotaCobrancaRepository notaCobrancaRepository;
    private final NotaCobrancaItemRepository notaCobrancaItemRepository;
    private final NotaCobrancaHistoricoService notaCobrancaHistoricoService;
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;
    private final UploadService uploadService;
    private final MensagemService mensagemService;

    public NotaCobrancaService(NotaCobrancaRepository notaCobrancaRepository,
                               NotaCobrancaItemRepository notaCobrancaItemRepository,
                               UploadRepository uploadRepository,
                               SumarioRepository sumarioRepository,
                               EstabelecimentoService estabelecimentoService,
                               FornecedorService fornecedorService,
                               EmailSenderService emailSenderService,
                               UsuarioService usuarioService,
                               NotaCobrancaHistoricoService notaCobrancaHistoricoService,
                               DocumentService documentService,
                               AwsS3Config awsS3Config,
                               UploadService uploadService,
                               MensagemService mensagemService) {
        this.notaCobrancaRepository = notaCobrancaRepository;
        this.notaCobrancaItemRepository = notaCobrancaItemRepository;
        this.uploadRepository = uploadRepository;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.fornecedorService = fornecedorService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.notaCobrancaHistoricoService = notaCobrancaHistoricoService;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
    }

    public Page<NotaCobrancaDTO> search(NotaCobrancaFilter notaCobrancaFilter, Pageable pageable) {
        setFilterEstabelecimentos(notaCobrancaFilter);

        // Get paged data
        Page<NotaCobrancaEntity> notaCobrancaEntityPage = notaCobrancaRepository.search(notaCobrancaFilter, pageable);

        // Generate new list
        List<NotaCobrancaDTO> notaCobrancaDTOList = new ArrayList<>();
        NotaCobrancaDTO notaCobrancaDTO;
        for (NotaCobrancaEntity notaCobrancaEntity : notaCobrancaEntityPage.getContent()) {
            notaCobrancaDTO = new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobrancaEntity);

            // Set cliente
            EstabelecimentoEntity estabelecimento =
                    estabelecimentoService.findById(notaCobrancaEntity.getEstabelecimento()).orElse(null);
            ClienteDTO clienteDTO = ClienteDTO
                    .builder()
                    .cpf_cnpj(notaCobrancaEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            notaCobrancaDTO.setCliente(clienteDTO);

            // Set beneficario
            AgenteEntity AgenteEntity = fornecedorService.findById(notaCobrancaEntity.getFornecedor()).orElse(null);
            FornecedorDTO fornecedorDTO =
                    FornecedorDTO
                            .builder()
                            .cpf_cnpj(notaCobrancaEntity.getFornecedor())
                            .nome(AgenteEntity != null ? AgenteEntity.getNome() : null)
                            .build();
            notaCobrancaDTO.setFornecedor(fornecedorDTO);

            notaCobrancaDTOList.add(notaCobrancaDTO);
        }

        // return new PageImpl
        return new PageImpl<>(notaCobrancaDTOList, pageable, notaCobrancaEntityPage.getTotalElements());
    }

    public List<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter) {
        setFilterEstabelecimentos(notaCobrancaFilter);
        return notaCobrancaRepository.search(notaCobrancaFilter);
    }

    public NotaCobrancaDTOList integration(NotaCobrancaFilter notaCobrancaFilter) {
        setFilterEstabelecimentos(notaCobrancaFilter);
        List<NotaCobrancaEntity> notaCobrancaEntities = notaCobrancaRepository.search(notaCobrancaFilter);

        List<NotaCobrancaDTO> notaCobrancaDTOList = new ArrayList<>();

        for (NotaCobrancaEntity notaCobranca : notaCobrancaEntities) {
            notaCobrancaDTOList.add(new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobranca));
        }
        return NotaCobrancaDTOList.builder().dtoList(notaCobrancaDTOList).build();
    }

    private void setFilterEstabelecimentos(NotaCobrancaFilter notaCobrancaFilter) {
        if (notaCobrancaFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(notaCobrancaFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            notaCobrancaFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(NotaCobrancaFilter notaCobrancaFilter) throws Exception {
        setFilterEstabelecimentos(notaCobrancaFilter);
        List<NotaCobrancaEntity> notaCobrancaEntityList = notaCobrancaRepository.search(notaCobrancaFilter);
        if (notaCobrancaEntityList.isEmpty()) {
            return null;
        }

        List<NotaCobrancaResponseDTO> notaCobrancaResponseDTOS = new ArrayList<>();

        for (NotaCobrancaEntity notaCobranca : notaCobrancaEntityList) {
            notaCobrancaResponseDTOS.add(new NotaCobrancaEntityToNotaCobrancaResponseDTO().transform(notaCobranca));
        }

        return new ExcelFileCreator().createLargeFile(notaCobrancaResponseDTOS,
                String.format("notaCobranca_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(NotaCobrancaFilter notaCobrancaFilter) throws Exception {
        List<NotaCobrancaEntity> notaCobrancaEntityList = search(notaCobrancaFilter);

        if (notaCobrancaEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(notaCobrancaEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("notaCobranca_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveNotaCobranca(NotaCobrancaEntity notaCobrancaEntity) {
        try {
            notaCobrancaRepository.save(notaCobrancaEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveNotaCobrancaHistorico(Long notaCobrancaId, String historico, String origem, LocalDateTime dhHistorico) {
        notaCobrancaHistoricoService.save(notaCobrancaId, historico, origem, dhHistorico);
    }

    public void saveItens(List<NotaCobrancaItemEntity> itens) {
        if (itens == null || itens.isEmpty()) {
            return;
        }
        notaCobrancaItemRepository.saveAll(itens);
    }

    public File getPdfFile(Long id) {
        Optional<NotaCobrancaEntity> notaCobrancaEntityOptional = this.notaCobrancaRepository.findById(id);
        if (notaCobrancaEntityOptional.isPresent()) {
            String filename = notaCobrancaEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_COBRANCA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + notaCobrancaEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<NotaCobrancaHistoricoEntity> optionalNotaCobrancaHistorico = this.notaCobrancaHistoricoService.findById(id);
        if (optionalNotaCobrancaHistorico.isPresent()) {
            String bucketname = null;
            Optional<NotaCobrancaEntity> optionalNotaCobrancaEntity = this.notaCobrancaRepository.findById(optionalNotaCobrancaHistorico.get().getNotaId());
            if (optionalNotaCobrancaEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_COBRANCA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + optionalNotaCobrancaEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, null);
        }
        return null;
    }

    public String getXML(Long id) {
        String result = null;
        Optional<NotaCobrancaEntity> notaCobrancaEntityOptional = this.notaCobrancaRepository.findById(id);
        if (notaCobrancaEntityOptional.isPresent()) {
            NotaCobrancaDTO notaCobrancaDTO = new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobrancaEntityOptional.get());
            result = notaCobrancaDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<NotaCobrancaEntity> notaCobrancaEntityOptional = this.notaCobrancaRepository.findById(id);
        if (notaCobrancaEntityOptional.isPresent()) {
            NotaCobrancaDTO notaCobrancaDTO = new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobrancaEntityOptional.get());

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(notaCobrancaDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public NotaCobrancaDTO getNotaCobrancaDTO(Long id) {
        Optional<NotaCobrancaEntity> notaCobrancaEntityOptional = this.notaCobrancaRepository.findById(id);
        if (notaCobrancaEntityOptional.isEmpty()) {
            return null;
        }
        List<NotaCobrancaItemEntity> itens = notaCobrancaItemRepository.findByNotaIdOrderByNumeroItemAsc(id);
        return new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobrancaEntityOptional.get(), itens);

    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param notaCobrancaFilter {@link NotaCobrancaFilter}
     * @return arquivo zip com notas de cobrança
     */
    public File downloadNotaCobranca(NotaCobrancaFilter notaCobrancaFilter) {
        List<NotaCobrancaEntity> notaCobranca;
        if (notaCobrancaFilter.getIds() != null) {
            notaCobranca = this.notaCobrancaRepository.findByIdIn(notaCobrancaFilter.getIds());
        } else {
            notaCobranca = this.search(notaCobrancaFilter);
        }
        if (notaCobranca == null || notaCobranca.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(notaCobranca);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param notaCobrancaFilter {@link NotaCobrancaFilter}
     * @return arquivo zip com notas de cobrança
     */
    public File downloadNotaCobrancaXmls(NotaCobrancaFilter notaCobrancaFilter) {
        log.info("DownloadNotaCobrancaXmls: started - filter {}", notaCobrancaFilter.toString());
        List<NotaCobrancaEntity> notasCobranca = this.search(notaCobrancaFilter);

        if (notasCobranca == null || notasCobranca.isEmpty()) return null;

        File file = new File(String.format("auto4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (NotaCobrancaEntity notaCobranca : notasCobranca) {
                uniqueList.add(notaCobranca.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (NotaCobrancaEntity notaCobranca : notasCobranca) {
                String xmlFilename= notaCobranca.getEstabelecimento() + "/notaCobranca-" + notaCobranca.getFornecedor() + "-" + notaCobranca.getNumeroNota().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                xmlString = new NotaCobrancaEntityToNotaCobrancaDTO().transform(notaCobranca).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadNotaCobrancaXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<NotaCobrancaEntity> notasCobrancas) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (NotaCobrancaEntity notaCobranca : notasCobrancas) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_COBRANCA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + notaCobranca.getEstabelecimento();
            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(notaCobranca.getCaminhoPDF());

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

    public NotaCobrancaEntity findById(Long id) {
        return this.notaCobrancaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public NotaCobrancaEntity findByUploadId(UUID id) {
        return this.notaCobrancaRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(NotaCobrancaEntity notaCobrancaEntity, UpdateNotaCobrancaDTO notaCobrancaToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (notaCobrancaToUpdate.getStatus() != null) {
            notaCobrancaEntity.setStatus(UploadStatus.valueOf(notaCobrancaToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (notaCobrancaToUpdate.getMensagem() != null && notaCobrancaToUpdate.getMensagem().getCodigo() != null && (!notaCobrancaToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(notaCobrancaToUpdate.getMensagem().getCodigo());
            if (this.notEqual(notaCobrancaEntity.getMensagem(), mensagemEntity)) {
                notaCobrancaEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (notaCobrancaToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            notaCobrancaEntity.setMensagem(null);
        }

        // 3. Campos básicos

        if (notaCobrancaToUpdate.getIndIntegrado() != null) {
            notaCobrancaEntity.setIndIntegrado(notaCobrancaToUpdate.getIndIntegrado());
        } else {
            notaCobrancaEntity.setIndIntegrado("S");
        }

        if (notaCobrancaToUpdate.getIndBaixado() != null) {
            notaCobrancaEntity.setIndBaixado(notaCobrancaToUpdate.getIndBaixado());
        }

        // Conversões de campos numéricos
        try {
            if (notaCobrancaToUpdate.getValorTotal() != null)
                notaCobrancaEntity.setValorTotal(Double.parseDouble(notaCobrancaToUpdate.getValorTotal()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = notaCobrancaEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(notaCobrancaEntity.getStatus());
            upload.setMensagem(notaCobrancaEntity.getMensagem());

            if (notaCobrancaEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (notaCobrancaEntity.getStatus().name().equals("REJECTED")) {
                if (notaCobrancaEntity.getMensagem() != null) {
                    upload.setEditable(!notaCobrancaEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(notaCobrancaEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da nota de cobrança";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("notaCobranca", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("cliente", upload.getCliente().getNome());
                        templateModel.put("cliente_cnpj", upload.getCliente().getId());
                        templateModel.put("status", upload.getSituacao().getLabel());
                        templateModel.put("observacao", upload.getObservacao());

                        emailSenderService.sendMessageUsingThymeleafTemplate(
                                upload.getUsuario().getEmail(),
                                subject, "notificacao-notaCobranca", templateModel);
                    }
                }
            }

            uploadService.saveUploadData(upload);
        }

        // 7. Persiste nota de cobrança
        this.saveNotaCobranca(notaCobrancaEntity);

        // 8. Historico
        this.saveNotaCobrancaHistorico(
                notaCobrancaEntity.getId(),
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

                    Optional<NotaCobrancaEntity> notaCobrancaEntityOptional = notaCobrancaRepository.findById(id);
                    if (notaCobrancaEntityOptional.isPresent()) {
                        NotaCobrancaEntity notaCobrancaEntity = notaCobrancaEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !notaCobrancaEntity.getStatus().equals(status)) {
                                notaCobrancaEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = notaCobrancaEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(notaCobrancaEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                notaCobrancaEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(notaCobrancaEntity.getIndBaixado(), indBaixado)) {
                                    notaCobrancaEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(notaCobrancaEntity.getIndIntegrado(), indIntegrado)) {
                                    notaCobrancaEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = notaCobrancaEntity.getUpload();
                                if (upload != null) {
                                    upload.setSituacao(notaCobrancaEntity.getStatus());
                                    upload.setMensagem(notaCobrancaEntity.getMensagem());
                                    if (notaCobrancaEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (notaCobrancaEntity.getStatus().name().equals("REJECTED")) {
                                        if (notaCobrancaEntity.getMensagem() != null) {
                                            upload.setEditable(!notaCobrancaEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(notaCobrancaEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da nota de cobrança";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("notaCobranca", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("cliente", upload.getCliente().getNome());
                                                templateModel.put("cliente_cnpj", upload.getCliente().getId());
                                                templateModel.put("status", upload.getSituacao().getLabel());
                                                templateModel.put("observacao", upload.getObservacao());
                                                try {
                                                    emailSenderService.sendMessageUsingThymeleafTemplate(
                                                            upload.getUsuario().getEmail(),
                                                            subject, "notificacao-notaCobranca", templateModel);
                                                } catch (MessagingException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        }

                                    }
                                    uploadService.saveUploadData(upload);
                                }
                                this.saveNotaCobranca(notaCobrancaEntity);
                                // Save invoice history
                                this.saveNotaCobrancaHistorico(
                                        notaCobrancaEntity.getId(),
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

    private String buildUploadMessage(NotaCobrancaEntity notaCobranca) {
        String mensagem = null;
        if (notaCobranca.getMensagem() != null) {
            mensagem = notaCobranca.getMensagem().getCodigo() + " - " + notaCobranca.getMensagem().getDescricao();
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        NotaCobrancaEntity notaCobranca = findById(id);
        notaCobranca.setIndBaixado("S");
        this.saveNotaCobranca(notaCobranca);
        // Save invoice history
        this.saveNotaCobrancaHistorico(
                notaCobranca.getId(),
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

    public Page<NotaCobrancaHistoricoEntity> getHistorico(Long nota_id, Pageable pageable) {
        return notaCobrancaHistoricoService.findByNotaId(nota_id, pageable);
    }
}
