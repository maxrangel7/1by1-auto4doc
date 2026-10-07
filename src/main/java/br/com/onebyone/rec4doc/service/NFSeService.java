package br.com.onebyone.rec4doc.service;

import br.com.onebyone.rec4doc.config.AwsS3Config;
import br.com.onebyone.rec4doc.db.entity.*;
import br.com.onebyone.rec4doc.db.model.*;
import br.com.onebyone.rec4doc.db.repository.NFSeFilter;
import br.com.onebyone.rec4doc.db.repository.NFSeRepository;
import br.com.onebyone.rec4doc.db.repository.UploadRepository;
import br.com.onebyone.rec4doc.db.repository.SumarioRepository;
import br.com.onebyone.rec4doc.model.*;
import br.com.onebyone.rec4doc.model.transformation.NFSeEntityToNFSeDTO;
import br.com.onebyone.rec4doc.model.transformation.NFSeEntityToNFSeFlatDTO;
import br.com.onebyone.rec4doc.util.ExcelFileCreator;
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
public class NFSeService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
    private final NFSeRepository nfSeRepository;
    private final UploadRepository uploadRepository;
    private final NFSeHistoricoService nfSeHistoricoService;
    private final NFSeCCeService nfSeCCeService;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final PrestadorService prestadorService;
    private final DocumentService documentService;
    private final UploadService uploadService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final AwsS3Config awsS3Config;

    private static final Map<String, Future<String>> CACHE_ESTABELECIMENTO = new ConcurrentHashMap<>();

    public NFSeService(NFSeRepository nfSeRepository, UploadRepository uploadRepository, NFSeHistoricoService nfSeHistoricoService, NFSeCCeService nfSeCCeService,
                       SumarioRepository sumarioRepository, EstabelecimentoService estabelecimentoService, PrestadorService prestadorService,
                       DocumentService documentService, UploadService uploadService, MensagemService mensagemService, EmailSenderService emailSenderService, UsuarioService usuarioService, AwsS3Config awsS3Config) {
        this.nfSeRepository = nfSeRepository;
        this.uploadRepository = uploadRepository;
        this.nfSeHistoricoService = nfSeHistoricoService;
        this.nfSeCCeService = nfSeCCeService;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.prestadorService = prestadorService;
        this.documentService = documentService;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.awsS3Config = awsS3Config;
    }

    public Page<NFSeDTO> search(NFSeFilter nfSeFilter, Pageable pageable) {
        setFilterEstabelecimentos(nfSeFilter);

        // Get paged data
        Page<NFSeEntity> nfSeEntityPage = nfSeRepository.search(nfSeFilter, pageable);

        // Generate new list
        List<NFSeDTO> nfseDTOList = new ArrayList<>();
        NFSeDTO nfSeDTO;
        for (NFSeEntity nfSeEntity : nfSeEntityPage.getContent()) {
            nfSeDTO = new NFSeEntityToNFSeDTO().transform(nfSeEntity);

            EstabelecimentoEntity estabelecimento = null;

            if (nfSeEntity.getEstabelecimento() != null) {
                estabelecimento = estabelecimentoService.findById(nfSeEntity.getEstabelecimento()).orElse(null);
            }
            TomadorDTO tomadorDTO = TomadorDTO
                    .builder()
                    .cpf_cnpj(nfSeEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            nfSeDTO.setTomador(tomadorDTO);

            // Set prestador
            AgenteEntity agenteEntity = null;

            if (nfSeEntity.getPrestador() != null) {
                agenteEntity = prestadorService.findById(nfSeEntity.getPrestador()).orElse(null);
            }
            PrestadorDTO prestadorDTO = PrestadorDTO.builder()
                    .cpf_cnpj(nfSeEntity.getPrestador())
                    .nome(agenteEntity != null ? agenteEntity.getNome() : null)
                    .build();
            nfSeDTO.setPrestador(prestadorDTO);

            nfseDTOList.add(nfSeDTO);
        }

        // return new PageImpl
        return new PageImpl<>(nfseDTOList, pageable, nfSeEntityPage.getTotalElements());
    }

    public List<NFSeEntity> search(NFSeFilter nfSeFilter) {
        setFilterEstabelecimentos(nfSeFilter);
        return nfSeRepository.search(nfSeFilter);
    }

    public NFSeDTOList integration(NFSeFilter nfSeFilter) {
        setFilterEstabelecimentos(nfSeFilter);
        List<NFSeEntity> nfseEntities = nfSeRepository.search(nfSeFilter);

        List<NFSeDTO> nfseDTOList = new ArrayList<>();

        for (NFSeEntity nfse : nfseEntities) {
            nfseDTOList.add(new NFSeEntityToNFSeDTO().transform(nfse));
        }
        return NFSeDTOList.builder().dtoList(nfseDTOList).build();
    }

    private void setFilterEstabelecimentos(NFSeFilter nfSeFilter) {
        if (nfSeFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(nfSeFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            nfSeFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(NFSeFilter nfSeFilter) throws Exception {
        setFilterEstabelecimentos(nfSeFilter);
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);
        if (nfSeEntityList.isEmpty()) {
            return null;
        }

        List<NFSeFlatDTO> nfSeFlatDTOS = new ArrayList<>();

        for (NFSeEntity nfse : nfSeEntityList) {
            nfSeFlatDTOS.add(new NFSeEntityToNFSeFlatDTO().transform(nfse));
        }

        //return new ExcelFileCreator().createFile(nfSeFlatDTOS,String.format("nfse_%s.xlsx", dateFormat.format(new Date())));
        return new ExcelFileCreator().createLargeFile(nfSeFlatDTOS,
                String.format("nfse_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(NFSeFilter nfSeFilter) throws Exception {
        List<NFSeEntity> nfSeEntityList = search(nfSeFilter);

        if (nfSeEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(nfSeEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("nfse_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveNFSe(NFSeEntity NFSeEntity) {
        try {
            nfSeRepository.save(NFSeEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveNFSeHistorico(Long nfseId, String historico, String origem, LocalDateTime dhHistorico, String caminhoPDF) {
        nfSeHistoricoService.save(nfseId, historico, origem, dhHistorico, caminhoPDF);
    }

    public File getPdfFile(Long id) {
        Optional<NFSeEntity> nfSeEntityOptional = this.nfSeRepository.findById(id);
        if (nfSeEntityOptional.isPresent()) {
            String filename = nfSeEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NFSE_BUCKET + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + nfSeEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<NFSeHistoricoEntity> optionalNFSeHistorico = this.nfSeHistoricoService.findById(id);
        if (optionalNFSeHistorico.isPresent()) {
            String bucketname = null;
            Optional<NFSeEntity> optionalNFSeEntity = this.nfSeRepository.findById(optionalNFSeHistorico.get().getNfseId());
            if (optionalNFSeEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NFSE_BUCKET + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + optionalNFSeEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, optionalNFSeHistorico.get().getCaminhoPDF());
        }
        return null;
    }

    /**
     * Para notas importadas pelo DFE (status RECEIVED_ADN) retorna o XML ORIGINAL armazenado no S3
     * (documento fiscal autêntico, com a tributação como emitida). Para os demais, ou em caso de
     * ausência/falha, retorna null para que o chamador use a geração a partir dos campos (comportamento atual).
     */
    private String getOriginalXmlIfAdn(NFSeEntity nfse) {
        if (nfse == null || nfse.getStatus() != UploadStatus.RECEIVED_ADN) {
            return null;
        }
        try {
            String caminhoXml = this.nfSeRepository.findCaminhoXmlById(nfse.getId()).orElse(null);
            if (caminhoXml == null || caminhoXml.trim().isEmpty()) {
                return null;
            }
            return documentService.getXmlFromS3Uri(caminhoXml.trim());
        } catch (Exception e) {
            log.warn("Falha ao obter XML original do S3 para NFSe id={}: {}", nfse.getId(), e.getMessage());
            return null;
        }
    }

    public String getXML(Long id) {
        String result = null;
        Optional<NFSeEntity> nfSeEntityOptional = this.nfSeRepository.findById(id);
        if (nfSeEntityOptional.isPresent()) {
            String original = getOriginalXmlIfAdn(nfSeEntityOptional.get());
            if (original != null) {
                return original;
            }
            NFSeDTO nfSeDTO = new NFSeEntityToNFSeDTO().transform(nfSeEntityOptional.get());
            result = nfSeDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<NFSeEntity> nfSeEntityOptional = this.nfSeRepository.findById(id);
        if (nfSeEntityOptional.isPresent()) {
            String original = getOriginalXmlIfAdn(nfSeEntityOptional.get());
            String xmlString = (original != null)
                    ? original
                    : new NFSeEntityToNFSeDTO().transform(nfSeEntityOptional.get()).asXmlString();

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(xmlString.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public NFSeDTO getNFSeDTO(Long id) {
        NFSeDTO result = null;
        Optional<NFSeEntity> nfSeEntityOptional = this.nfSeRepository.findById(id);
        if (nfSeEntityOptional.isPresent()) {
            result = new NFSeEntityToNFSeDTO().transform(nfSeEntityOptional.get());
        }
        return result;
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param nfseFilter {@link NFSeFilter}
     * @return arquivo zip com notas
     */
    public File downloadNFSe(NFSeFilter nfseFilter) {
        List<NFSeEntity> nfses;
        if (nfseFilter.getIds() != null) {
            nfses = this.nfSeRepository.findByIdIn(nfseFilter.getIds());
        } else {
            nfses = this.search(nfseFilter);
        }
        if (nfses == null || nfses.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(nfses);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param nfseFilter {@link NFSeFilter}
     * @return arquivo zip com notas
     */
    public File downloadNFSeXmls(NFSeFilter nfseFilter) {
        log.info("DownloadNFSeXmls: started - filter {}", nfseFilter.toString());
        List<NFSeEntity> nfses = this.search(nfseFilter);

        if (nfses == null || nfses.isEmpty()) return null;

        File file = new File(String.format("rec4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (NFSeEntity nfse : nfses) {
                uniqueList.add(nfse.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (NFSeEntity nfse : nfses) {
                String xmlFilename= nfse.getEstabelecimento() + "/nfse-" + nfse.getPrestador() + "-" + nfse.getNumeroNota().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                String originalAdn = getOriginalXmlIfAdn(nfse);
                xmlString = (originalAdn != null) ? originalAdn : new NFSeEntityToNFSeDTO().transform(nfse).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadNFSeXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<NFSeEntity> nfses) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (NFSeEntity nfse : nfses) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NFSE_BUCKET + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + nfse.getEstabelecimento();

            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(nfse.getCaminhoPDF());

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

    public NFSeEntity findById(Long id) {
        return this.nfSeRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public NFSeEntity findByUploadId(UUID id) {
        return this.nfSeRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(NFSeEntity nfSeEntity, UpdateNFSeDTO nfseToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (nfseToUpdate.getStatus() != null) {
            nfSeEntity.setStatus(UploadStatus.valueOf(nfseToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (nfseToUpdate.getMensagem() != null && nfseToUpdate.getMensagem().getCodigo() != null && (!nfseToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(nfseToUpdate.getMensagem().getCodigo());
            if (this.notEqual(nfSeEntity.getMensagem(), mensagemEntity)) {
                nfSeEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (nfseToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            nfSeEntity.setMensagem(null);
        }

        // 3. Campos básicos
        nfSeEntity.setObservacao(nfseToUpdate.getObservacao());
        nfSeEntity.setDhPrevisaoPagamento(nfseToUpdate.getDhPrevisaoPagamento());

        if (nfseToUpdate.getIndIntegrado() != null) {
            nfSeEntity.setIndIntegrado(nfseToUpdate.getIndIntegrado());
        } else {
            nfSeEntity.setIndIntegrado("S");
        }

        if (nfseToUpdate.getIndBaixado() != null) {
            nfSeEntity.setIndBaixado(nfseToUpdate.getIndBaixado());
        }

        // 4. Campos adicionais do DTO
        nfSeEntity.setCodigoVerificacao(nfseToUpdate.getCodigoVerificacao());
        nfSeEntity.setServico(nfseToUpdate.getCodigoServico());
        nfSeEntity.setOrdemServico(nfseToUpdate.getOrdemServico());
        nfSeEntity.setOrdemServicoLinha(nfseToUpdate.getOrdemServicoLinha());

        // Conversões de campos numéricos
        try {
            if (nfseToUpdate.getValorNota() != null)
                nfSeEntity.setValorNota(Double.parseDouble(nfseToUpdate.getValorNota()));
            if (nfseToUpdate.getValorServico() != null)
                nfSeEntity.setValorServico(Double.parseDouble(nfseToUpdate.getValorServico()));
            if (nfseToUpdate.getValorIss() != null)
                nfSeEntity.setValorIss(Double.parseDouble(nfseToUpdate.getValorIss()));
            if (nfseToUpdate.getValorPis() != null)
                nfSeEntity.setValorPis(Double.parseDouble(nfseToUpdate.getValorPis()));
            if (nfseToUpdate.getValorCofins() != null)
                nfSeEntity.setValorCofins(Double.parseDouble(nfseToUpdate.getValorCofins()));
            if (nfseToUpdate.getValorIrrf() != null)
                nfSeEntity.setValorIrrf(Double.parseDouble(nfseToUpdate.getValorIrrf()));
            if (nfseToUpdate.getValorInss() != null)
                nfSeEntity.setValorInss(Double.parseDouble(nfseToUpdate.getValorInss()));
            if (nfseToUpdate.getValorCsll() != null)
                nfSeEntity.setValorCsll(Double.parseDouble(nfseToUpdate.getValorCsll()));
            if (nfseToUpdate.getValorCbs() != null)
                nfSeEntity.setValorCbs(Double.parseDouble(nfseToUpdate.getValorCbs()));
            if (nfseToUpdate.getValorIbs() != null)
                nfSeEntity.setValorIbs(Double.parseDouble(nfseToUpdate.getValorIbs()));
            if (nfseToUpdate.getValorPcc() != null)
                nfSeEntity.setValorPcc(Double.parseDouble(nfseToUpdate.getValorPcc()));
            if (nfseToUpdate.getValorDeducao() != null)
                nfSeEntity.setValorDeducao(Double.parseDouble(nfseToUpdate.getValorDeducao()));
            if (nfseToUpdate.getAliqIss() != null)
                nfSeEntity.setAliqIss(Double.parseDouble(nfseToUpdate.getAliqIss()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // Conversões de flags "S"/"N"
        if (nfseToUpdate.getCancelada() != null)
            nfSeEntity.setCancelada(nfseToUpdate.getCancelada());
        if (nfseToUpdate.getIssRetido() != null)
            nfSeEntity.setIssRetido(nfseToUpdate.getIssRetido());

        // 5. Montagem da observação final
        String observacao = buildUploadMessage(nfSeEntity);
        if (customMessage && nfseToUpdate.getMensagem().getDescricao() != null) {
            observacao = observacao.replace("{0}", nfseToUpdate.getMensagem().getDescricao());
            nfSeEntity.setObservacao(observacao);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = nfSeEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(nfSeEntity.getStatus());
            upload.setObservacao(observacao);
            upload.setDhPrevisaoPagamento(nfSeEntity.getDhPrevisaoPagamento());
            upload.setMensagem(nfSeEntity.getMensagem());

            if (nfSeEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (nfSeEntity.getStatus().name().equals("REJECTED")) {
                if (nfSeEntity.getMensagem() != null) {
                    upload.setEditable(!nfSeEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(nfSeEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da nota";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("nota", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("tomador", upload.getCliente().getNome());
                        templateModel.put("tomador_cnpj", upload.getCliente().getId());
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

        // 7. Persiste NFSe
        this.saveNFSe(nfSeEntity);

        // 8. Historico
        this.saveNFSeHistorico(
                nfSeEntity.getId(),
                "Alteração do status",
                "Integração",
                LocalDateTime.now(),
                null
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

                    Optional<NFSeEntity> nfSeEntityOptional = nfSeRepository.findById(id);
                    if (nfSeEntityOptional.isPresent()) {
                        NFSeEntity nfSeEntity = nfSeEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Ordem servico
                            String ordemServico = getValueWorksheetCell(row.getCell(34));
                            if (ordemServico != null) ordemServico = ordemServico.split("\\.")[0];
                            if (this.notEqual(nfSeEntity.getOrdemServico(), ordemServico)) {
                                nfSeEntity.setOrdemServico(ordemServico);
                                changedRecord = true;
                            }

                            // Ordem servico linha
                            String ordemServicoLinha = getValueWorksheetCell(row.getCell(35));
                            if (ordemServicoLinha != null) ordemServicoLinha = ordemServicoLinha.split("\\.")[0];
                            if (this.notEqual(nfSeEntity.getOrdemServicoLinha(), ordemServicoLinha)) {
                                nfSeEntity.setOrdemServicoLinha(ordemServicoLinha);
                                changedRecord = true;
                            }

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !nfSeEntity.getStatus().equals(status)) {
                                nfSeEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = nfSeEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(nfSeEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                nfSeEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // Invoice comment
                            String observacao = getValueWorksheetCell(row.getCell(39));
                            if (this.notEqual(nfSeEntity.getObservacao(), observacao)) {
                                nfSeEntity.setObservacao(observacao);
                                changedRecord = true;
                            }

                            // Payment forecast
                            String previsaoPagamento = getValueWorksheetCell(row.getCell(40));
                            if (previsaoPagamento != null) {
                                LocalDateTime dhPrevisaoPagamento = LocalDateTime.parse(previsaoPagamento);
                                if (this.notEqual(nfSeEntity.getDhPrevisaoPagamento(), dhPrevisaoPagamento)) {
                                    nfSeEntity.setDhPrevisaoPagamento(dhPrevisaoPagamento);
                                    changedRecord = true;
                                }
                            } else {
                                nfSeEntity.setDhPrevisaoPagamento(null);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(nfSeEntity.getIndBaixado(), indBaixado)) {
                                    nfSeEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(nfSeEntity.getIndIntegrado(), indIntegrado)) {
                                    nfSeEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = nfSeEntity.getUpload();
                                if (upload != null) {
                                    upload.setOrdemServico(nfSeEntity.getOrdemServico());
                                    upload.setOrdemServicoLinha(nfSeEntity.getOrdemServicoLinha());
                                    upload.setSituacao(nfSeEntity.getStatus());
                                    upload.setObservacao(buildUploadMessage(nfSeEntity));
                                    upload.setMensagem(nfSeEntity.getMensagem());
                                    upload.setDhPrevisaoPagamento(nfSeEntity.getDhPrevisaoPagamento());

                                    if (nfSeEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (nfSeEntity.getStatus().name().equals("REJECTED")) {
                                        if (nfSeEntity.getMensagem() != null) {
                                            upload.setEditable(!nfSeEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(nfSeEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da nota";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("nota", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("tomador", upload.getAgente().getNome());
                                                templateModel.put("tomador_cnpj", upload.getAgente().getId());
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
                                this.saveNFSe(nfSeEntity);
                                // Save invoice history
                                this.saveNFSeHistorico(
                                        nfSeEntity.getId(),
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

    public NFSeEntity updateOrderNumber(UUID id, UpdateOrdemNumberDTO dto) {
        NFSeEntity nfse = findByUploadId(id);
        nfse.setStatus(UploadStatus.RECEIVED);
        nfse.setMensagem(null);
        nfse.setOrdemServico(dto.getOrdemServico());
        nfse.setOrdemServicoLinha(dto.getOrdemServicoLinha());
        nfse.setDhUltimaAlteracaoPrestador(LocalDateTime.now());
        nfse.setIndIntegrado("N");

        this.saveNFSe(nfse);
        // Save invoice history
        this.saveNFSeHistorico(
                nfse.getId(),
                "Alteração número ordem de compra",
                "Fornecedor",
                LocalDateTime.now(),
                null);

        return findById(nfse.getId());
    }

    private String buildUploadMessage(NFSeEntity nfSe) {
        String mensagem = null;
        if (nfSe.getMensagem() != null) {
            mensagem = nfSe.getMensagem().getCodigo() + " - " + nfSe.getMensagem().getDescricao();
        }

        if (nfSe.getObservacao() != null && !nfSe.getObservacao().isEmpty()) {
            if (mensagem != null) {
                mensagem = mensagem + " " + nfSe.getObservacao();
            } else {
                mensagem = nfSe.getObservacao();
            }
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        NFSeEntity nfse = findById(id);
        nfse.setIndBaixado("S");
        this.saveNFSe(nfse);
        // Save invoice history
        this.saveNFSeHistorico(
                nfse.getId(),
                "Download do XML",
                "Integração",
                LocalDateTime.now(),
                null);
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

    public Page<NFSeHistoricoEntity> getHistorico(Long  nfse_id, Pageable pageable) {
        return nfSeHistoricoService.findByNfseId(nfse_id, pageable);
    }

    public NFSeCCeEntity saveNFSeCCe(Long nfseId, int sequence, LocalDateTime dhCorrecao, LocalDateTime dhRecepcao, String caminhoPDF) {
        return nfSeCCeService.save(nfseId,sequence, dhCorrecao,dhRecepcao,caminhoPDF);
    }

}