package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.BoletoFilter;
import br.com.onebyone.auto4doc.db.repository.BoletoRepository;
import br.com.onebyone.auto4doc.db.repository.UploadRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.model.transformation.BoletoEntityToBoletoDTO;
import br.com.onebyone.auto4doc.model.transformation.BoletoEntityToBoletoFlatDTO;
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
public class BoletoService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
    private final BoletoRepository boletoRepository;
    private final UploadRepository uploadRepository;
    private final BoletoHistoricoService boletoHistoricoService;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final BeneficiarioService beneficiarioService;
    private final DocumentService documentService;
    private final UploadService uploadService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final AwsS3Config awsS3Config;

    private static final Map<String, Future<String>> CACHE_ESTABELECIMENTO = new ConcurrentHashMap<>();

    public BoletoService(BoletoRepository boletoRepository, UploadRepository uploadRepository, BoletoHistoricoService boletoHistoricoService,
                       SumarioRepository sumarioRepository, EstabelecimentoService estabelecimentoService, BeneficiarioService beneficiarioService,
                       DocumentService documentService, UploadService uploadService, MensagemService mensagemService, EmailSenderService emailSenderService, UsuarioService usuarioService, AwsS3Config awsS3Config) {
        this.boletoRepository = boletoRepository;
        this.uploadRepository = uploadRepository;
        this.boletoHistoricoService = boletoHistoricoService;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.beneficiarioService = beneficiarioService;
        this.documentService = documentService;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.awsS3Config = awsS3Config;
    }

    public Page<BoletoDTO> search(BoletoFilter boletoFilter, Pageable pageable) {
        setFilterEstabelecimentos(boletoFilter);

        // Get paged data
        Page<BoletoEntity> boletoEntityPage = boletoRepository.search(boletoFilter, pageable);

        // Generate new list
        List<BoletoDTO> boletoDTOList = new ArrayList<>();
        BoletoDTO boletoDTO;
        for (BoletoEntity boletoEntity : boletoEntityPage.getContent()) {
            boletoDTO = new BoletoEntityToBoletoDTO().transform(boletoEntity);

            // Set pagador
            EstabelecimentoEntity estabelecimento =
                    estabelecimentoService.findById(boletoEntity.getEstabelecimento()).orElse(null);
            PagadorDTO pagadorDTO = PagadorDTO
                    .builder()
                    .cpf_cnpj(boletoEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            boletoDTO.setPagador(pagadorDTO);

            // Set beneficario
            BeneficiarioEntity beneficiarioEntity = beneficiarioService.findById(boletoEntity.getBeneficiario()).orElse(null);
            BeneficiarioDTO beneficiarioDTO =
                    BeneficiarioDTO
                            .builder()
                            .cpf_cnpj(boletoEntity.getBeneficiario())
                            .nome(beneficiarioEntity != null ? beneficiarioEntity.getNome() : null)
                            .build();
            boletoDTO.setBeneficiario(beneficiarioDTO);

            boletoDTOList.add(boletoDTO);
        }

        // return new PageImpl
        return new PageImpl<>(boletoDTOList, pageable, boletoEntityPage.getTotalElements());
    }

    public List<BoletoEntity> search(BoletoFilter boletoFilter) {
        setFilterEstabelecimentos(boletoFilter);
        return boletoRepository.search(boletoFilter);
    }

    public BoletoDTOList integration(BoletoFilter boletoFilter) {
        setFilterEstabelecimentos(boletoFilter);
        List<BoletoEntity> boletoEntities = boletoRepository.search(boletoFilter);

        List<BoletoDTO> boletoDTOList = new ArrayList<>();

        for (BoletoEntity boleto : boletoEntities) {
            boletoDTOList.add(new BoletoEntityToBoletoDTO().transform(boleto));
        }
        return BoletoDTOList.builder().dtoList(boletoDTOList).build();
    }

    private void setFilterEstabelecimentos(BoletoFilter boletoFilter) {
        if (boletoFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(boletoFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            boletoFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(BoletoFilter boletoFilter) throws Exception {
        setFilterEstabelecimentos(boletoFilter);
        List<BoletoEntity> boletoEntityList = boletoRepository.search(boletoFilter);
        if (boletoEntityList.isEmpty()) {
            return null;
        }

        List<BoletoFlatDTO> boletoFlatDTOS = new ArrayList<>();

        for (BoletoEntity boleto : boletoEntityList) {
            boletoFlatDTOS.add(new BoletoEntityToBoletoFlatDTO().transform(boleto));
        }

        return new ExcelFileCreator().createLargeFile(boletoFlatDTOS,
                String.format("boleto_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(BoletoFilter boletoFilter) throws Exception {
        List<BoletoEntity> boletoEntityList = search(boletoFilter);

        if (boletoEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(boletoEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("boleto_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveBoleto(BoletoEntity boletoEntity) {
        try {
            boletoRepository.save(boletoEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveBoletoHistorico(Long boletoId, String historico, String origem, LocalDateTime dhHistorico) {
        boletoHistoricoService.save(boletoId, historico, origem, dhHistorico);
    }

    public File getPdfFile(Long id) {
        Optional<BoletoEntity> boletoEntityOptional = this.boletoRepository.findById(id);
        if (boletoEntityOptional.isPresent()) {
            String filename = boletoEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + boletoEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<BoletoHistoricoEntity> optionalBoletoHistorico = this.boletoHistoricoService.findById(id);
        if (optionalBoletoHistorico.isPresent()) {
            String bucketname = null;
            Optional<BoletoEntity> optionalBoletoEntity = this.boletoRepository.findById(optionalBoletoHistorico.get().getBoletoId());
            if (optionalBoletoEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + optionalBoletoEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, null);
        }
        return null;
    }

    public String getXML(Long id) {
        String result = null;
        Optional<BoletoEntity> boletoEntityOptional = this.boletoRepository.findById(id);
        if (boletoEntityOptional.isPresent()) {
            BoletoDTO boletoDTO = new BoletoEntityToBoletoDTO().transform(boletoEntityOptional.get());
            result = boletoDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<BoletoEntity> boletoEntityOptional = this.boletoRepository.findById(id);
        if (boletoEntityOptional.isPresent()) {
            BoletoDTO boletoDTO = new BoletoEntityToBoletoDTO().transform(boletoEntityOptional.get());

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(boletoDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public BoletoDTO getBoletoDTO(Long id) {
        BoletoDTO result = null;
        Optional<BoletoEntity> boletoEntityOptional = this.boletoRepository.findById(id);
        if (boletoEntityOptional.isPresent()) {
            result = new BoletoEntityToBoletoDTO().transform(boletoEntityOptional.get());
        }
        return result;
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param boletoFilter {@link BoletoFilter}
     * @return arquivo zip com notas
     */
    public File downloadBoleto(BoletoFilter boletoFilter) {
        List<BoletoEntity> boletos;
        if (boletoFilter.getIds() != null) {
            boletos = this.boletoRepository.findByIdIn(boletoFilter.getIds());
        } else {
            boletos = this.search(boletoFilter);
        }
        if (boletos == null || boletos.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(boletos);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param boletoFilter {@link BoletoFilter}
     * @return arquivo zip com notas
     */
    public File downloadBoletoXmls(BoletoFilter boletoFilter) {
        log.info("DownloadBoletoXmls: started - filter {}", boletoFilter.toString());
        List<BoletoEntity> boletos = this.search(boletoFilter);

        if (boletos == null || boletos.isEmpty()) return null;

        File file = new File(String.format("auto4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (BoletoEntity boleto : boletos) {
                uniqueList.add(boleto.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (BoletoEntity boleto : boletos) {
                String xmlFilename= boleto.getEstabelecimento() + "/boleto-" + boleto.getBeneficiario() + "-" + boleto.getNumeroDocumento().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                xmlString = new BoletoEntityToBoletoDTO().transform(boleto).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadBoletoXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<BoletoEntity> boletos) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (BoletoEntity boleto : boletos) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + boleto.getEstabelecimento();

            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(boleto.getCaminhoPDF());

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

    public BoletoEntity findById(Long id) {
        return this.boletoRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public BoletoEntity findByUploadId(UUID id) {
        return this.boletoRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(BoletoEntity boletoEntity, UpdateBoletoDTO boletoToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (boletoToUpdate.getStatus() != null) {
            boletoEntity.setStatus(UploadStatus.valueOf(boletoToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (boletoToUpdate.getMensagem() != null && boletoToUpdate.getMensagem().getCodigo() != null && (!boletoToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(boletoToUpdate.getMensagem().getCodigo());
            if (this.notEqual(boletoEntity.getMensagem(), mensagemEntity)) {
                boletoEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (boletoToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            boletoEntity.setMensagem(null);
        }

        // 3. Campos básicos
        boletoEntity.setObservacao(boletoToUpdate.getObservacao());
        boletoEntity.setDhPrevisaoPagamento(boletoToUpdate.getDhPrevisaoPagamento());

        if (boletoToUpdate.getIndIntegrado() != null) {
            boletoEntity.setIndIntegrado(boletoToUpdate.getIndIntegrado());
        } else {
            boletoEntity.setIndIntegrado("S");
        }

        if (boletoToUpdate.getIndBaixado() != null) {
            boletoEntity.setIndBaixado(boletoToUpdate.getIndBaixado());
        }

        // 4. Campos adicionais do DTO
        boletoEntity.setCodigoVerificacao(boletoToUpdate.getCodigoVerificacao());
        boletoEntity.setServico(boletoToUpdate.getCodigoServico());
        boletoEntity.setOrdemServico(boletoToUpdate.getOrdemServico());
        boletoEntity.setOrdemServicoLinha(boletoToUpdate.getOrdemServicoLinha());

        // Conversões de campos numéricos
        try {
            if (boletoToUpdate.getValorNota() != null)
                boletoEntity.setValorNota(Double.parseDouble(boletoToUpdate.getValorNota()));
            if (boletoToUpdate.getValorServico() != null)
                boletoEntity.setValorServico(Double.parseDouble(boletoToUpdate.getValorServico()));
            if (boletoToUpdate.getValorIss() != null)
                boletoEntity.setValorIss(Double.parseDouble(boletoToUpdate.getValorIss()));
            if (boletoToUpdate.getValorPis() != null)
                boletoEntity.setValorPis(Double.parseDouble(boletoToUpdate.getValorPis()));
            if (boletoToUpdate.getValorCofins() != null)
                boletoEntity.setValorCofins(Double.parseDouble(boletoToUpdate.getValorCofins()));
            if (boletoToUpdate.getValorIrrf() != null)
                boletoEntity.setValorIrrf(Double.parseDouble(boletoToUpdate.getValorIrrf()));
            if (boletoToUpdate.getValorInss() != null)
                boletoEntity.setValorInss(Double.parseDouble(boletoToUpdate.getValorInss()));
            if (boletoToUpdate.getValorCsll() != null)
                boletoEntity.setValorCsll(Double.parseDouble(boletoToUpdate.getValorCsll()));
            if (boletoToUpdate.getValorCbs() != null)
                boletoEntity.setValorCbs(Double.parseDouble(boletoToUpdate.getValorCbs()));
            if (boletoToUpdate.getValorIbs() != null)
                boletoEntity.setValorIbs(Double.parseDouble(boletoToUpdate.getValorIbs()));
            if (boletoToUpdate.getValorPcc() != null)
                boletoEntity.setValorPcc(Double.parseDouble(boletoToUpdate.getValorPcc()));
            if (boletoToUpdate.getValorDeducao() != null)
                boletoEntity.setValorDeducao(Double.parseDouble(boletoToUpdate.getValorDeducao()));
            if (boletoToUpdate.getAliqIss() != null)
                boletoEntity.setAliqIss(Double.parseDouble(boletoToUpdate.getAliqIss()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // Conversões de flags "S"/"N"
        if (boletoToUpdate.getCancelada() != null)
            boletoEntity.setCancelada(boletoToUpdate.getCancelada());
        if (boletoToUpdate.getIssRetido() != null)
            boletoEntity.setIssRetido(boletoToUpdate.getIssRetido());

        // 5. Montagem da observação final
        String observacao = buildUploadMessage(boletoEntity);
        if (customMessage && boletoToUpdate.getMensagem().getDescricao() != null) {
            observacao = observacao.replace("{0}", boletoToUpdate.getMensagem().getDescricao());
            boletoEntity.setObservacao(observacao);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = boletoEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(boletoEntity.getStatus());
            upload.setObservacao(observacao);
            upload.setDhPrevisaoPagamento(boletoEntity.getDhPrevisaoPagamento());
            upload.setMensagem(boletoEntity.getMensagem());

            if (boletoEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (boletoEntity.getStatus().name().equals("REJECTED")) {
                if (boletoEntity.getMensagem() != null) {
                    upload.setEditable(!boletoEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(boletoEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da nota";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("nota", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("tomador", upload.getTomador().getNome());
                        templateModel.put("tomador_cnpj", upload.getTomador().getId());
                        templateModel.put("status", upload.getSituacao().getLabel());
                        templateModel.put("observacao", upload.getObservacao());

                        emailSenderService.sendMessageUsingThymeleafTemplate(
                                upload.getUsuario().getEmail(),
                                subject, "notificacao-nota", templateModel);
                    }
                }
            }

            uploadService.saveUploadData(upload);
        }

        // 7. Persiste boleto
        this.saveBoleto(boletoEntity);

        // 8. Historico
        this.saveBoletoHistorico(
                boletoEntity.getId(),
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

                    Optional<BoletoEntity> boletoEntityOptional = boletoRepository.findById(id);
                    if (boletoEntityOptional.isPresent()) {
                        BoletoEntity boletoEntity = boletoEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !boletoEntity.getStatus().equals(status)) {
                                boletoEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = boletoEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(boletoEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                boletoEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(boletoEntity.getIndBaixado(), indBaixado)) {
                                    boletoEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(boletoEntity.getIndIntegrado(), indIntegrado)) {
                                    boletoEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = boletoEntity.getUpload();
                                if (upload != null) {
                                    upload.setSituacao(boletoEntity.getStatus());
                                    upload.setMensagem(boletoEntity.getMensagem());
                                    if (boletoEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (boletoEntity.getStatus().name().equals("REJECTED")) {
                                        if (boletoEntity.getMensagem() != null) {
                                            upload.setEditable(!boletoEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(boletoEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da nota";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("nota", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("tomador", upload.getTomador().getNome());
                                                templateModel.put("tomador_cnpj", upload.getTomador().getId());
                                                templateModel.put("status", upload.getSituacao().getLabel());
                                                templateModel.put("observacao", upload.getObservacao());
                                                try {
                                                    emailSenderService.sendMessageUsingThymeleafTemplate(
                                                            upload.getUsuario().getEmail(),
                                                            subject, "notificacao-nota", templateModel);
                                                } catch (MessagingException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        }

                                    }
                                    uploadService.saveUploadData(upload);
                                }
                                this.saveBoleto(boletoEntity);
                                // Save invoice history
                                this.saveBoletoHistorico(
                                        boletoEntity.getId(),
                                        "Alteração via planilha",
                                        usuario.getNome(),
                                        LocalDateTime.now(),
                                        null);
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

    private String buildUploadMessage(BoletoEntity boleto) {
        String mensagem = null;
        if (boleto.getMensagem() != null) {
            mensagem = boleto.getMensagem().getCodigo() + " - " + boleto.getMensagem().getDescricao();
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        BoletoEntity boleto = findById(id);
        boleto.setIndBaixado("S");
        this.saveBoleto(boleto);
        // Save invoice history
        this.saveBoletoHistorico(
                boleto.getId(),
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

    public Page<BoletoHistoricoEntity> getHistorico(Long  boleto_id, Pageable pageable) {
        return boletoHistoricoService.findByBoletoId(boleto_id, pageable);
    }

}