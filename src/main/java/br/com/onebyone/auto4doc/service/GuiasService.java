package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.GuiasFilter;
import br.com.onebyone.auto4doc.db.repository.GuiasRepository;
import br.com.onebyone.auto4doc.db.repository.UploadRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.model.transformation.GuiasEntityToGuiasDTO;
import br.com.onebyone.auto4doc.model.transformation.GuiasEntityToGuiasFlatDTO;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.NestedExceptionUtils;

import javax.mail.MessagingException;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class GuiasService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
    private final GuiasRepository guiasRepository;
    private final UploadRepository uploadRepository;
    private final GuiasHistoricoService guiasHistoricoService;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final ArrecadadorService arrecadadorService;
    private final DocumentService documentService;
    private final UploadService uploadService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final AwsS3Config awsS3Config;

    private static final Map<String, Future<String>> CACHE_ESTABELECIMENTO = new ConcurrentHashMap<>();

    public GuiasService(GuiasRepository guiasRepository, UploadRepository uploadRepository, GuiasHistoricoService guiasHistoricoService,
                         SumarioRepository sumarioRepository, EstabelecimentoService estabelecimentoService, ArrecadadorService arrecadadorService,
                         DocumentService documentService, UploadService uploadService, MensagemService mensagemService, EmailSenderService emailSenderService, UsuarioService usuarioService, AwsS3Config awsS3Config) {
        this.guiasRepository = guiasRepository;
        this.uploadRepository = uploadRepository;
        this.guiasHistoricoService = guiasHistoricoService;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.arrecadadorService = arrecadadorService;
        this.documentService = documentService;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.awsS3Config = awsS3Config;
    }

    public Page<GuiasDTO> search(GuiasFilter guiasFilter, Pageable pageable) {
        setFilterEstabelecimentos(guiasFilter);

        // Get paged data
        Page<GuiasEntity> guiasEntityPage = guiasRepository.search(guiasFilter, pageable);

        // Generate new list
        List<GuiasDTO> guiasDTOList = new ArrayList<>();
        GuiasDTO guiasDTO;
        for (GuiasEntity guiasEntity : guiasEntityPage.getContent()) {
            guiasDTO = new GuiasEntityToGuiasDTO().transform(guiasEntity);

            // Set pagador
            EstabelecimentoEntity estabelecimento =
                    estabelecimentoService.findById(guiasEntity.getEstabelecimento()).orElse(null);
            ContribuinteDTO contribuinteDTO = ContribuinteDTO
                    .builder()
                    .cpf_cnpj(guiasEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            guiasDTO.setContribuinte(contribuinteDTO);

            // Set beneficario
            AgenteEntity AgenteEntity = arrecadadorService.findById(guiasEntity.getArrecadador()).orElse(null);
            ArrecadadorDTO arrecadadorDTO =
                    ArrecadadorDTO
                            .builder()
                            .codigo(guiasEntity.getArrecadador())
                            .nome(AgenteEntity != null ? AgenteEntity.getNome() : null)
                            .build();
            guiasDTO.setArrecadador(arrecadadorDTO);

            guiasDTOList.add(guiasDTO);
        }

        // return new PageImpl
        return new PageImpl<>(guiasDTOList, pageable, guiasEntityPage.getTotalElements());
    }

    public List<GuiasEntity> search(GuiasFilter guiasFilter) {
        setFilterEstabelecimentos(guiasFilter);
        return guiasRepository.search(guiasFilter);
    }

    public GuiasDTOList integration(GuiasFilter guiasFilter) {
        setFilterEstabelecimentos(guiasFilter);
        List<GuiasEntity> guiasEntities = guiasRepository.search(guiasFilter);

        List<GuiasDTO> guiasDTOList = new ArrayList<>();

        for (GuiasEntity guias : guiasEntities) {
            guiasDTOList.add(new GuiasEntityToGuiasDTO().transform(guias));
        }
        return GuiasDTOList.builder().dtoList(guiasDTOList).build();
    }

    private void setFilterEstabelecimentos(GuiasFilter guiasFilter) {
        if (guiasFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(guiasFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            guiasFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(GuiasFilter guiasFilter) throws Exception {
        setFilterEstabelecimentos(guiasFilter);
        List<GuiasEntity> guiasEntityList = guiasRepository.search(guiasFilter);
        if (guiasEntityList.isEmpty()) {
            return null;
        }

        List<GuiasFlatDTO> guiasFlatDTOS = new ArrayList<>();

        for (GuiasEntity guias : guiasEntityList) {
            guiasFlatDTOS.add(new GuiasEntityToGuiasFlatDTO().transform(guias));
        }

        return new ExcelFileCreator().createLargeFile(guiasFlatDTOS,
                String.format("guia_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(GuiasFilter guiasFilter) throws Exception {
        List<GuiasEntity> guiasEntityList = search(guiasFilter);

        if (guiasEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(guiasEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("guia_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveGuias(GuiasEntity guiasEntity) {
        try {
            guiasRepository.save(guiasEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveGuiasHistorico(Long guiasId, String historico, String origem, LocalDateTime dhHistorico) {
        guiasHistoricoService.save(guiasId, historico, origem, dhHistorico);
    }

    public File getPdfFile(Long id) {
        Optional<GuiasEntity> guiasEntityOptional = this.guiasRepository.findById(id);
        if (guiasEntityOptional.isPresent()) {
            String filename = guiasEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.GUIAS_BUCKET + "/" + AwsS3Config.CONTRIBUINTE_BUCKET + "/" + guiasEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<GuiasHistoricoEntity> optionalGuiasHistorico = this.guiasHistoricoService.findById(id);
        if (optionalGuiasHistorico.isPresent()) {
            String bucketname = null;
            Optional<GuiasEntity> optionalGuiasEntity = this.guiasRepository.findById(optionalGuiasHistorico.get().getGuiasId());
            if (optionalGuiasEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.GUIAS_BUCKET + "/" + AwsS3Config.CONTRIBUINTE_BUCKET + "/" + optionalGuiasEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, null);
        }
        return null;
    }

    public String getXML(Long id) {
        String result = null;
        Optional<GuiasEntity> guiasEntityOptional = this.guiasRepository.findById(id);
        if (guiasEntityOptional.isPresent()) {
            GuiasDTO guiasDTO = new GuiasEntityToGuiasDTO().transform(guiasEntityOptional.get());
            result = guiasDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<GuiasEntity> guiasEntityOptional = this.guiasRepository.findById(id);
        if (guiasEntityOptional.isPresent()) {
            GuiasDTO guiasDTO = new GuiasEntityToGuiasDTO().transform(guiasEntityOptional.get());

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(guiasDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public GuiasDTO getGuiasDTO(Long id) {
        GuiasDTO result = null;
        Optional<GuiasEntity> guiasEntityOptional = this.guiasRepository.findById(id);
        if (guiasEntityOptional.isPresent()) {
            result = new GuiasEntityToGuiasDTO().transform(guiasEntityOptional.get());
        }
        return result;
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param guiasFilter {@link GuiasFilter}
     * @return arquivo zip com notas
     */
    public File downloadGuias(GuiasFilter guiasFilter) {
        List<GuiasEntity> guias;
        if (guiasFilter.getIds() != null) {
            guias = this.guiasRepository.findByIdIn(guiasFilter.getIds());
        } else {
            guias = this.search(guiasFilter);
        }
        if (guias == null || guias.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(guias);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param guiasFilter {@link GuiasFilter}
     * @return arquivo zip com notas
     */
    public File downloadGuiasXmls(GuiasFilter guiasFilter) {
        log.info("DownloadGuiasXmls: started - filter {}", guiasFilter.toString());
        List<GuiasEntity> guias = this.search(guiasFilter);

        if (guias == null || guias.isEmpty()) return null;

        File file = new File(String.format("auto4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (GuiasEntity guia : guias) {
                uniqueList.add(guia.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (GuiasEntity guia : guias) {
                String xmlFilename= guia.getEstabelecimento() + "/guia-" + guia.getArrecadador() + "-" + guia.getNumeroGuia().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                xmlString = new GuiasEntityToGuiasDTO().transform(guia).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadGuiasXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<GuiasEntity> guias) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (GuiasEntity guia : guias) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.GUIAS_BUCKET + "/" + AwsS3Config.CONTRIBUINTE_BUCKET + "/" + guia.getEstabelecimento();
            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(guia.getCaminhoPDF());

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

    public GuiasEntity findById(Long id) {
        return this.guiasRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public GuiasEntity findByUploadId(UUID id) {
        return this.guiasRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(GuiasEntity guiasEntity, UpdateGuiasDTO guiasToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (guiasToUpdate.getStatus() != null) {
            guiasEntity.setStatus(UploadStatus.valueOf(guiasToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (guiasToUpdate.getMensagem() != null && guiasToUpdate.getMensagem().getCodigo() != null && (!guiasToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(guiasToUpdate.getMensagem().getCodigo());
            if (this.notEqual(guiasEntity.getMensagem(), mensagemEntity)) {
                guiasEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (guiasToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            guiasEntity.setMensagem(null);
        }

        // 3. Campos básicos

        if (guiasToUpdate.getIndIntegrado() != null) {
            guiasEntity.setIndIntegrado(guiasToUpdate.getIndIntegrado());
        } else {
            guiasEntity.setIndIntegrado("S");
        }

        if (guiasToUpdate.getIndBaixado() != null) {
            guiasEntity.setIndBaixado(guiasToUpdate.getIndBaixado());
        }

        // 4. Campos adicionais do DTO
//        guiasEntity.setCodigoVerificacao(guiasToUpdate.getCodigoVerificacao());
//        guiasEntity.setServico(guiasToUpdate.getCodigoServico());
//        guiasEntity.setOrdemServico(guiasToUpdate.getOrdemServico());
//        guiasEntity.setOrdemServicoLinha(guiasToUpdate.getOrdemServicoLinha());

        // Conversões de campos numéricos
        try {
            if (guiasToUpdate.getValorAcrescimo() != null)
                guiasEntity.setValorAcrescimo(Double.parseDouble(guiasToUpdate.getValorAcrescimo()));
            if (guiasToUpdate.getValorJuros() != null)
                guiasEntity.setValorJuros(Double.parseDouble(guiasToUpdate.getValorJuros()));
            if (guiasToUpdate.getValorReceita() != null)
                guiasEntity.setValorReceita(Double.parseDouble(guiasToUpdate.getValorReceita()));
            if (guiasToUpdate.getValorDocumento() != null)
                guiasEntity.setValorDocumento(Double.parseDouble(guiasToUpdate.getValorDocumento()));
            if (guiasToUpdate.getValorMulta() != null)
                guiasEntity.setValorMulta(Double.parseDouble(guiasToUpdate.getValorMulta()));
            if (guiasToUpdate.getValorCobrado() != null)
                guiasEntity.setValorCobrado(Double.parseDouble(guiasToUpdate.getValorCobrado()));
            if (guiasToUpdate.getValorDeducoes() != null)
                guiasEntity.setValorDeducoes(Double.parseDouble(guiasToUpdate.getValorDeducoes()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = guiasEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(guiasEntity.getStatus());
            upload.setMensagem(guiasEntity.getMensagem());

            if (guiasEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (guiasEntity.getStatus().name().equals("REJECTED")) {
                if (guiasEntity.getMensagem() != null) {
                    upload.setEditable(!guiasEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(guiasEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da guia";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("guia", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("contribuinte", upload.getCliente().getNome());
                        templateModel.put("contribuinte_cnpj", upload.getCliente().getId());
                        templateModel.put("status", upload.getSituacao().getLabel());
                        templateModel.put("observacao", upload.getObservacao());

                        emailSenderService.sendMessageUsingThymeleafTemplate(
                                upload.getUsuario().getEmail(),
                                subject, "notificacao-guia", templateModel);
                    }
                }
            }

            uploadService.saveUploadData(upload);
        }

        // 7. Persiste guias
        this.saveGuias(guiasEntity);

        // 8. Historico
        this.saveGuiasHistorico(
                guiasEntity.getId(),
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

                    Optional<GuiasEntity> guiasEntityOptional = guiasRepository.findById(id);
                    if (guiasEntityOptional.isPresent()) {
                        GuiasEntity guiasEntity = guiasEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !guiasEntity.getStatus().equals(status)) {
                                guiasEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = guiasEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(guiasEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                guiasEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(guiasEntity.getIndBaixado(), indBaixado)) {
                                    guiasEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(guiasEntity.getIndIntegrado(), indIntegrado)) {
                                    guiasEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = guiasEntity.getUpload();
                                if (upload != null) {
                                    upload.setSituacao(guiasEntity.getStatus());
                                    upload.setMensagem(guiasEntity.getMensagem());
                                    if (guiasEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (guiasEntity.getStatus().name().equals("REJECTED")) {
                                        if (guiasEntity.getMensagem() != null) {
                                            upload.setEditable(!guiasEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(guiasEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da guia";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("guia", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("contribuinte", upload.getCliente().getNome());
                                                templateModel.put("contibuinte_cnpj", upload.getCliente().getId());
                                                templateModel.put("status", upload.getSituacao().getLabel());
                                                templateModel.put("observacao", upload.getObservacao());
                                                try {
                                                    emailSenderService.sendMessageUsingThymeleafTemplate(
                                                            upload.getUsuario().getEmail(),
                                                            subject, "notificacao-guia", templateModel);
                                                } catch (MessagingException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        }

                                    }
                                    uploadService.saveUploadData(upload);
                                }
                                this.saveGuias(guiasEntity);
                                // Save invoice history
                                this.saveGuiasHistorico(
                                        guiasEntity.getId(),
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

    private String buildUploadMessage(GuiasEntity guias) {
        String mensagem = null;
        if (guias.getMensagem() != null) {
            mensagem = guias.getMensagem().getCodigo() + " - " + guias.getMensagem().getDescricao();
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        GuiasEntity guias = findById(id);
        guias.setIndBaixado("S");
        this.saveGuias(guias);
        // Save invoice history
        this.saveGuiasHistorico(
                guias.getId(),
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

    public Page<GuiasHistoricoEntity> getHistorico(Long  guias_id, Pageable pageable) {
        return guiasHistoricoService.findByGuiasId(guias_id, pageable);
    }

}