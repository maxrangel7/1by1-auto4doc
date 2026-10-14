package br.com.onebyone.rec4doc.messaging;

import br.com.onebyone.rec4doc.db.entity.*;
import br.com.onebyone.rec4doc.db.model.UploadStatus;
import br.com.onebyone.rec4doc.db.repository.BoletoFilter;
import br.com.onebyone.rec4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.rec4doc.db.repository.EmpresaEstabelecimentoBeneficiarioRepository;
import br.com.onebyone.rec4doc.db.repository.FaturaFilter;
import br.com.onebyone.rec4doc.db.repository.FaturaRepository;
import br.com.onebyone.rec4doc.db.repository.NotaCobrancaFilter;
import br.com.onebyone.rec4doc.db.repository.NotaCobrancaRepository;
import br.com.onebyone.rec4doc.db.repository.GuiasFilter;
import br.com.onebyone.rec4doc.db.repository.NotaDebitoFilter;
import br.com.onebyone.rec4doc.db.repository.NFSeFilter;
import br.com.onebyone.rec4doc.messaging.fatura.EstabelecimentoCadastroResult;
import br.com.onebyone.rec4doc.messaging.guias.handler.GuiasHandler;
import br.com.onebyone.rec4doc.messaging.notaDebito.handler.NotaDebitoHandler;

import static br.com.onebyone.rec4doc.messaging.fatura.handler.FaturaHandler.handleFaturaInformation;
import static br.com.onebyone.rec4doc.messaging.notaCobranca.handler.NotaCobrancaHandler.handleNotaCobrancaInformation;
import br.com.onebyone.rec4doc.service.*;
import br.com.onebyone.rec4doc.util.Generator;
import br.com.onebyone.rec4doc.util.BoletoBarcodeUtils;
import br.com.onebyone.rec4doc.util.BoletoPdfBarcodeExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.mail.MessagingException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

import static br.com.onebyone.rec4doc.messaging.nfse.handler.NFSeHandler.handleInvoiceInformation;
import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.normalizeString;
import br.com.onebyone.rec4doc.messaging.boletos.handler.BoletoHandler;

@Slf4j
@Component
public class TextractHandler {
    private static final String CODIGO_FATURA_DUPLICADA = "411";
    private static final String TEXTRACT_QUERY_NACIONAL = "{\"Queries\": [{\"Text\": \"IRRF\", \"Alias\": \"irrf\"}, {\"Text\":\"Contribuicao Previdenciaria - Retida\", \"Alias\":\"inss\" }, {\"Text\": \"Contribuicoes Sociais - Retidas\", \"Alias\": \"pcc\"}, {\"Text\": \"PIS - Debito\", \"Alias\": \"pis\"}, {\"Text\": \"COFINS - Debito\", \"Alias\": \"cofins\"}]}";
    private static final Pattern BOLETO_LINHA_DIGITAVEL = Pattern.compile("\\d{5}\\.\\d{5}\\s\\d{5}\\.\\d{6}\\s\\d{5}\\.\\d{6}\\s\\d\\s\\d{14}");
    private static final Pattern BOLETO_CODIGO_BARRAS = Pattern.compile("\\d{44}");
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;
    private final NFSeService nfSeService;
    private final UploadService uploadService;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;
    private final EmpresaEstabelecimentoBeneficiarioRepository empresaEstabelecimentoBeneficiarioRepository;
    private final EmpresaService empresaService;
    private final ServicoService servicoService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final MunicipioService municipioService;
    private final TextractAdditionalQueryPublisher textractAdditionalQueryPublisher;
    private final BoletoHandler boletoHandler;
    private final BoletoService boletoService;
    private final BeneficiarioService beneficiarioService;
    private final GuiasHandler guiasHandler;
    private final GuiasService guiasService;
    private final ArrecadadorService arrecadadorService;
    private final NotaDebitoHandler notaDebitoHandler;
    private final NotaDebitoService notaDebitoService;
    private final FornecedorService fornecedorService;
    private final FaturaService faturaService;
    private final FaturaRepository faturaRepository;
    private final NotaCobrancaService notaCobrancaService;
    private final NotaCobrancaRepository notaCobrancaRepository;

    @Value("${spring.profiles.active}")
    private String environment;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService,
                           EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository,
                           EmpresaEstabelecimentoBeneficiarioRepository empresaEstabelecimentoBeneficiarioRepository,
                           EmpresaService empresaService,
                           ServicoService servicoService,
                           MensagemService mensagemService,
                           EmailSenderService emailSenderService,
                           MunicipioService municipioService,
                           TextractAdditionalQueryPublisher textractAdditionalQueryPublisher,
                           BoletoHandler boletoHandler,
                           BoletoService boletoService,
                           BeneficiarioService beneficiarioService,
                           GuiasHandler guiasHandler,
                           GuiasService guiasService,
                           ArrecadadorService arrecadadorService,
                           FaturaService faturaService,
                           FaturaRepository faturaRepository,
                           NotaCobrancaService notaCobrancaService,
                           NotaCobrancaRepository notaCobrancaRepository,
                           NotaDebitoHandler notaDebitoHandler,
                           NotaDebitoService notaDebitoService,
                           FornecedorService fornecedorService
    ) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
        this.empresaEstabelecimentoBeneficiarioRepository = empresaEstabelecimentoBeneficiarioRepository;
        this.empresaService = empresaService;
        this.servicoService = servicoService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.municipioService = municipioService;
        this.textractAdditionalQueryPublisher = textractAdditionalQueryPublisher;
        this.boletoHandler = boletoHandler;
        this.boletoService = boletoService;
        this.beneficiarioService = beneficiarioService;
        this.guiasHandler = guiasHandler;
        this.guiasService = guiasService;
        this.arrecadadorService = arrecadadorService;
        this.notaDebitoHandler = notaDebitoHandler;
        this.notaDebitoService = notaDebitoService;
        this.fornecedorService = fornecedorService;
        this.faturaService = faturaService;
        this.faturaRepository = faturaRepository;
        this.notaCobrancaService = notaCobrancaService;
        this.notaCobrancaRepository = notaCobrancaRepository;
    }

    private String detectDocumentType(String content) {
        if (content == null || content.isEmpty()) return "UNKNOWN";

        String normalized = content.toUpperCase();

        // GUIAS
        if (normalized.contains("GUIA DE RECOLHIMENTO") ||
                normalized.contains("DIVIDA ATIVA") ||
                normalized.contains("ISSQN E TAXAS") ||
                normalized.contains("DOCUMENTO DE RECOLHIMENTO") ||
                normalized.contains("DOCUMENTO DE ARRECADAÇÃO") ||
                normalized.contains("DARF") ||
                normalized.contains("GNRE") ||
                normalized.contains("ARRECADADOR")) {

            return "GUIAS";
        }

        // NFSE
        if (normalized.contains("NOTA FISCAL") ||
                normalized.contains("NFS-E") ||
                normalized.contains("CODIGO DE VERIFICACAO")) {

            return "NFSE";
        }

        if (normalizeString(content).contains("nota de cobranca") || normalizeString(content).contains("nota de cobrança")) {
            return "NOTA_COBRANCA";
        }

        if (normalizeString(content).contains("nota de debito")) {
            return "NOTA DE DEBITO";
        }

        // FATURAS
        if (normalized.contains("DOCUMENTO FORNECEDOR") || (normalized.contains("FATURA") && normalized.contains("VENCIMENTO"))) {
            return "FATURA";
        }

        // BOLETO
        if (BOLETO_LINHA_DIGITAVEL.matcher(content).find() ||
                BOLETO_CODIGO_BARRAS.matcher(content).find() ||
                normalized.contains("LINHA DIGITÁVEL") ||
                normalized.contains("NOSSO NÚMERO") ||
                normalized.contains("BOLETO")) {

            return "BOLETO";
        }

        return "UNKNOWN";
    }

    public void handle(String processId, String content) {
        log.info("Recebendo mensagem {}", processId);
        Optional<UploadEntity> optionalUploadEntity = uploadService.findById(UUID.fromString(processId.replace("upload/", "")));
        if (optionalUploadEntity.isEmpty()) {
            log.error("Não há upload pendente para essa mensagem");
            return;
        }
        UploadEntity uploadEntity = optionalUploadEntity.get();

        if (uploadEntity.getDataEnvio() == null) {
            uploadEntity.setDataEnvio(LocalDateTime.now());
        }
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        String documentType = detectDocumentType(content);
        log.info("Upload {}: tipo de documento detectado={}", uploadEntity.getId(), documentType);

        if ("NFSE".equals(documentType)) {
            uploadEntity.setTipoDoc("NFSe");
            uploadService.saveUploadData(uploadEntity);
        }

        if ("BOLETO".equals(documentType)) {
            uploadEntity.setTipoDoc("Boleto");
            uploadService.saveUploadData(uploadEntity);
        }

        if ("GUIAS".equals(documentType)) {
            uploadEntity.setTipoDoc("Guia");
            uploadService.saveUploadData(uploadEntity);
        }

        if ("FATURA".equals(documentType)) {
            uploadEntity.setTipoDoc("Fatura");
            uploadService.saveUploadData(uploadEntity);
        }

        if ("NOTA_COBRANCA".equals(documentType)) {
            uploadEntity.setTipoDoc("Nota de Cobrança");
            uploadService.saveUploadData(uploadEntity);
        }

        if ("NOTA DE DEBITO".equals(documentType)) {
            uploadEntity.setTipoDoc("Nota de Débito");
            uploadService.saveUploadData(uploadEntity);
        }

        try {
            switch (documentType) {
                case "BOLETO":
                    handleBoleto(content, uploadEntity);
                    break;

                case "GUIAS":
                    handleGuias(content, uploadEntity);
                    break;

                case "NFSE":
                    handleNFSe(content, uploadEntity);
                    break;

                case "FATURA":
                    handleFatura(content, uploadEntity);
                    break;

                case "NOTA_COBRANCA":
                    handleNotaCobranca(content, uploadEntity);
                    break;

                case "NOTA DE DEBITO":
                    handleNotaDebito(content, uploadEntity);
                    break;

                default:
                    rejectUpload(uploadEntity, "Tipo de documento não identificado");
            }

        } catch (Exception e) {
            log.error("Erro inesperado", e);

            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapUpload(uploadEntity, e.getMessage()));
            uploadEntity.setSituacao(UploadStatus.PROCESSING);
        }
    }

    private void handleBoleto(String content, UploadEntity upload) {

        log.info("Processando BOLETO");

        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        BoletoEntity boleto = criarBoletoBase(upload);
        AgenteEntity beneficiario = new AgenteEntity();
        boolean processed;

        try {
            processed = boletoHandler.handleBoletoInformation(
                    content, boleto, beneficiario, estabelecimento
            );
        } catch (TextractHandlerException e) {
            log.error("Erro ao processar boleto", e);
            rejectUpload(upload, "Erro ao processar boleto");
            return;
        }

        if (!processed) {
            rejectUpload(upload, "Documento não reconhecido como boleto válido");
            return;
        }

        validarCodigoBarrasPdf(upload, boleto.getCodigoBarras());

        salvarBeneficiarioSeNaoExiste(beneficiario);

        preencherUploadComBoleto(upload, boleto, beneficiario, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeBoleto(boleto, upload, beneficiario, estabelecimento)) return;

        salvarNovoBoleto(boleto, upload, beneficiario, estabelecimento);
    }

    private void handleGuias(String content, UploadEntity upload) {

        log.info("Processando DOCUMENTO DE ARRECADAÇÃO");

        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        GuiasEntity guia = criarGuiaBase(upload);
        AgenteEntity arrecadador = new AgenteEntity();
        boolean processed;

        try {
            processed = guiasHandler.handleGuiaInformation(
                    content, guia, arrecadador, estabelecimento
            );
        } catch (TextractHandlerException e) {
            log.error("Erro ao processar guia", e);
            rejectUpload(upload, "Erro ao processar guia");
            return;
        }

        if (!processed) {
            rejectUpload(upload, "Documento não reconhecido como guia válida");
            return;
        }

        validarCodigoBarrasPdf(upload, guia.getCodigoNumerico());

        salvarArrecadadorSeNaoExiste(arrecadador);

        preencherUploadComGuia(upload, guia, arrecadador, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeGuia(guia, upload, arrecadador, estabelecimento)) return;

        salvarNovaGuia(guia, upload, arrecadador, estabelecimento);
    }

    private void handleFatura(String content, UploadEntity upload) {
        log.info("Processando FATURA");

        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        FaturaEntity fatura = criarFaturaBase(upload);
        AgenteEntity fornecedor = new AgenteEntity();
        boolean processed;

        try {
            processed = handleFaturaInformation(content, fatura, fornecedor, estabelecimento);
        } catch (TextractHandlerException e) {
            log.error("Erro ao processar fatura", e);
            rejectUpload(upload, "Erro ao processar fatura");
            return;
        }

        if (!processed) {
            rejectUpload(upload, "Documento não reconhecido como fatura válida");
            return;
        }

        salvarFornecedorSeNaoExiste(fornecedor);

        preencherUploadComFatura(upload, fatura, fornecedor, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeFatura(fatura, upload, fornecedor, estabelecimento)) return;

        salvarNovaFatura(fatura, upload, fornecedor, estabelecimento);
    }

    private void handleNotaCobranca(String content, UploadEntity upload) {
        log.info("Processando NOTA DE COBRANCA");

        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NotaCobrancaEntity nota = criarNotaCobrancaBase(upload);
        List<NotaCobrancaItemEntity> itens = new ArrayList<>();
        AgenteEntity fornecedor = new AgenteEntity();
        boolean processed;

        try {
            processed = handleNotaCobrancaInformation(content, nota, itens, fornecedor, estabelecimento);
        } catch (TextractHandlerException e) {
            log.error("Erro ao processar nota de cobranca", e);
            rejectUpload(upload, "Erro ao processar nota de cobranca");
            return;
        }

        if (!processed) {
            log.warn("Nota de cobranca rejeitada uploadId={}: extracao incompleta ou fornecedor desconhecido",
                    upload.getId());
            rejectUpload(upload, "Documento nao reconhecido como nota de cobranca valida");
            return;
        }

        salvarFornecedorSeNaoExiste(fornecedor);
        preencherUploadComNotaCobranca(upload, nota, fornecedor, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeNotaCobranca(nota, upload, fornecedor)) return;

        salvarNovaNotaCobranca(nota, itens, upload, fornecedor, estabelecimento);
    }

    private void handleNFSe(String content, UploadEntity upload) {

        log.info("Processando NFSE");

        AgenteEntity prestador = new AgenteEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NFSeEntity nfse = criarNFSeBase(upload);

        try {
            if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {
                MensagemEntity msg = mensagemService.get("001");
                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(msg.getCodigo() + " - " + msg.getDescricao());
                upload.setIndExcluir("S");

                uploadService.saveUploadData(upload);
                return;
            }
        } catch (TextractHandlerException e) {
            log.error("Erro ao extrair dados da NFSe", e);
            rejectUpload(upload, "Erro ao processar NFSe");
            return;
        }

        if (!validarNFSe(nfse, upload)) return;

        salvarPrestadorSeNaoExiste(prestador);

        preencherUploadComNFSe(upload, nfse, prestador, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeOuCCe(nfse, upload, prestador, estabelecimento)) return;

        salvarNovaNFSe(nfse, upload, prestador, estabelecimento);
    }

    private void handleNotaDebito(String content, UploadEntity upload) {

        log.info("Processando NOTA DE DEBITO");

        AgenteEntity fornecedor = new AgenteEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NotaDebitoEntity notaDebito = criarNotaDebitoBase(upload);
        boolean processed;

        try {
            processed = notaDebitoHandler.handleNotaDebitoInformation(
                    content, notaDebito, fornecedor, estabelecimento
            );
        } catch (TextractHandlerException e) {
            log.error("Erro ao processar nota de debito", e);
            rejectUpload(upload, "Erro ao processar nota de debito");
            return;
        }

        if (!processed) {
            rejectUpload(upload, "Documento não reconhecido como nota de debito válida");
            return;
        }

        salvarFornecedorSeNaoExiste(fornecedor);

        preencherUploadComNotaDebito(upload, notaDebito, fornecedor, estabelecimento);

        estabelecimento = validarEstabelecimento(upload, estabelecimento);
        if (estabelecimento == null) return;

        if (processarDuplicidadeNotaDebito(notaDebito, upload, fornecedor, estabelecimento)) return;

        salvarNovaNotaDebito(notaDebito, upload, fornecedor, estabelecimento);
    }

    private BoletoEntity criarBoletoBase(UploadEntity upload) {
        BoletoEntity boleto = new BoletoEntity();

        boleto.setUpload(upload);
        boleto.setStatus(UploadStatus.RECEIVED);
        boleto.setDataUpload(upload.getDataEnvio());
        boleto.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));

        return boleto;
    }


    private void salvarBeneficiarioSeNaoExiste(AgenteEntity beneficiario) {
        if (beneficiario.getId() == null) return;

        Optional<AgenteEntity> existente = beneficiarioService.findById(beneficiario.getId());

        AgenteEntity agente;

        if (existente.isPresent()) {
            agente = existente.get();
        } else {
            log.info("Beneficiario não existe, salvando...");
            agente = beneficiario;
        }

        agente.setIndBeneficiario("S");

        beneficiarioService.save(agente);
    }

    private void preencherUploadComBoleto(UploadEntity upload,
                                          BoletoEntity boleto,
                                          AgenteEntity beneficiario,
                                          EstabelecimentoEntity estabelecimento) {

        upload.setAgente(beneficiario);
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(boleto.getNumeroDocumento());
        upload.setDataEmissao(boleto.getDataDocumento().atStartOfDay());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("Boleto");

        // Nome do PDF
        String numeroDocumento = boleto.getNumeroDocumento().replaceAll("/", "_");

        boleto.setCaminhoPDF(
                "boleto_" + beneficiario.getId() + "_" +
                        StringUtils.leftPad(numeroDocumento, 9, "0") + ".pdf"
        );
    }

    private String validarCodigoBarrasPdf(UploadEntity upload, String codigoTextract) {

        if (codigoTextract == null || codigoTextract.isBlank()) {
            log.warn("Upload {}: textract sem código de barras", upload.getId());
            return codigoTextract;
        }

        File pdf = uploadService.getUploadPdfFile(upload);

        try {

            if (pdf == null || !pdf.exists()) {
                return codigoTextract;
            }

            Optional<String> pdfCodigoOpt = BoletoPdfBarcodeExtractor.extract(pdf);

            if (pdfCodigoOpt.isEmpty()) {
                return codigoTextract;
            }

            String pdfCodigo = pdfCodigoOpt.get();

            if (BoletoBarcodeUtils.areEquivalent(codigoTextract, pdfCodigo)) {
                return codigoTextract;
            }

            return BoletoBarcodeUtils.reconcile(codigoTextract, pdfCodigo);

        } catch (Exception e) {

            log.warn("Erro validando código de barras", e);
            return codigoTextract;

        } finally {
            if (pdf != null && pdf.exists()) {
                try {
                    Files.deleteIfExists(pdf.toPath());
                } catch (IOException e) {
                    log.debug("Falha ao remover PDF temporário: {}", e.getMessage());
                }
            }
        }
    }

    private boolean processarDuplicidadeBoleto(BoletoEntity boleto,
                                               UploadEntity upload,
                                               AgenteEntity beneficiario,
                                               EstabelecimentoEntity estabelecimento) {

        BoletoFilter filter = new BoletoFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setBeneficiario(beneficiario.getId());
        filter.setNumeroDocumento(boleto.getNumeroDocumento());
        filter.setBuscaExata(true);

        List<BoletoEntity> existentes = boletoService.search(filter);

        if (existentes.isEmpty()) return false;

        BoletoEntity saved = existentes.get(0);

        // ❌ Nota duplicada
        MensagemEntity msg = mensagemService.get("211");

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDataUpload().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);

        return true;
    }

    private void salvarNovoBoleto(BoletoEntity boleto,
                                  UploadEntity upload,
                                  AgenteEntity beneficiario,
                                  EstabelecimentoEntity estabelecimento
    ) {

        try {
            uploadService.copyBoletoToPagador(boleto);

            boleto.setStatus(upload.getSituacao());
            boleto.setCaminhoPDF(boleto.getCaminhoPDF().replace("upload/", ""));

            // Validação de prazo
            if (isDocumentOutOfDate(
                    estabelecimento,
                    beneficiario,
                    boleto.getDataDocumento(),
                    boleto.getDataUpload().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                boleto.setStatus(UploadStatus.REJECTED);
                boleto.setMensagem(msg);
                boleto.setIndBaixado("S");
                boleto.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(
                        boleto.getMensagem(),
                        null,
                        null
                ));
            }

            boletoService.saveBoleto(boleto);

            // Histórico
            String origem = upload.getUsuario().getNome();
            if (upload.getUsuario().isExterno()) {
                origem = "Beneficiario: " + origem;
            }

            boletoService.saveBoletoHistorico(
                    boleto.getId(),
                    "Carga no Portal",
                    origem,
                    LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Erro ao salvar Boleto", e);

            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapDocs(upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");

            upload.setAgente(null);
            upload.setCliente(null);
            boleto.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setProtocolo(boleto.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private NFSeEntity criarNFSeBase(UploadEntity upload) {
        NFSeEntity nfse = new NFSeEntity();

        nfse.setUpload(upload);
        nfse.setStatus(UploadStatus.RECEIVED);
        nfse.setDhRecepcao(upload.getDataEnvio());
        nfse.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));
        nfse.setDhUltimaAlteracaoPrestador(nfse.getDhRecepcao());
        nfse.setIndPossuiCce("N");

        return nfse;
    }

    private boolean validarNFSe(NFSeEntity nfse, UploadEntity upload) {
        if (!"S".equals(nfse.getIndPossuiCce())) {
            String erro = checkNfseData(nfse);

            if (erro != null) {
                log.error("Erro no leitor - documento: {} / id: {}", nfse.getUpload().getNomeArquivo(),nfse.getUpload().getId());
                sendEmail("Erro no processamento do arquivo pdf", getStringObjectMap(nfse, upload, erro));
                return false;
            }
        }
        return true;
    }

    private void salvarPrestadorSeNaoExiste(AgenteEntity prestador) {
        if (prestador.getId() == null) return;

        Optional<AgenteEntity> existente = prestadorService.findById(prestador.getId());

        AgenteEntity agente;

        if (existente.isPresent()) {
            agente = existente.get();
        } else {
            log.info("Prestador não existe, salvando...");
            agente = prestador;
        }

        agente.setIndPrestador("S");

        prestadorService.save(agente);
    }

    private void preencherUploadComNFSe(UploadEntity upload,
                                        NFSeEntity nfse,
                                        AgenteEntity prestador,
                                        EstabelecimentoEntity estabelecimento) {

        upload.setAgente(prestador);
        upload.setRazaoSocial(estabelecimento.getNome());
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(nfse.getNumeroNota());
        upload.setSerieNota(nfse.getSerie());
        upload.setDataEmissao(nfse.getDhEmissao());
        upload.setOrdemServico(nfse.getOrdemServico());
        upload.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("NFSe");

        // Nome do PDF
        String numeroNota = nfse.getNumeroNota().replaceAll("/", "_");

        nfse.setCaminhoPDF(
                "nfse_" + prestador.getId() + "_" +
                        StringUtils.leftPad(numeroNota, 9, "0") + ".pdf"
        );
    }


    private boolean processarDuplicidadeOuCCe(NFSeEntity nfse,
                                              UploadEntity upload,
                                              AgenteEntity prestador,
                                              EstabelecimentoEntity estabelecimento) {

        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());
        filter.setBuscaExata(true);
        String numeroNota = nfse.getNumeroNota().replaceAll("/", "_");

        List<NFSeEntity> existentes = nfSeService.search(filter);

        if (existentes.isEmpty()) {

            // Se for Carta de Correção / Registro de Ocorrência,
            // rejeita o upload, pois não existe uma nota para atualizar.
            if ("S".equals(nfse.getIndPossuiCce())) {

                MensagemEntity msg = mensagemService.get("212"); // código da mensagem

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao("Carta de Correção recebida antes da NFS-e correspondente.");
                upload.setIndEditar("N");
                upload.setIndExcluir("S");
                upload.setEditable(false);

                uploadService.saveUploadData(upload);

                return true;
            }

            // Nota normal: continua o processamento normalmente
            return false;
        }

        NFSeEntity saved = existentes.get(0);

        // ✔️ CCe
        if ("S".equals(nfse.getIndPossuiCce())) {
            saved.setIndPossuiCce("S");

            if (nfse.getOrdemServico() != null && !nfse.getOrdemServico().isEmpty()) {
                saved.setOrdemServico(nfse.getOrdemServico());
                saved.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
            }

            nfSeService.saveNFSe(saved);

            String[] strings = nfse.getObservacao().split(";");
            String tipoDocumento = strings[0];
            String numeroDocumento = strings[1];
            String dataDocumento = strings[2];
            String observacaoDocumento = strings[3];

            LocalDateTime dhDocumento = LocalDate.parse(dataDocumento, DateTimeFormatter.ofPattern("dd/MM/yyyy")).atStartOfDay();

            // Save the PDF file of the invoice correction letter.
            String sufixo = tipoDocumento.equals("CARTA_CORRECAO") ? "_cce_" : "_oco_";
            String cceFilename = "nfse_" +
                    prestador.getId() +
                    "_" +
                    StringUtils.leftPad(numeroNota, 9, "0") +
                    sufixo +
                    dhDocumento.format(DateTimeFormatter.ofPattern("yyyyMMdd")) +
                    ".pdf";

            nfse.setCaminhoPDF(cceFilename);
            uploadService.copyNFSeToTomador(nfse);

            if (tipoDocumento.equals("CARTA_CORRECAO")) {
                NFSeCCeEntity nfSeCCeEntity = nfSeService.saveNFSeCCe(
                        saved.getId(),
                        Integer.parseInt(numeroDocumento),
                        dhDocumento,
                        nfse.getDhRecepcao(),
                        nfse.getCaminhoPDF()
                );
                observacaoDocumento = observacaoDocumento + " - " + dataDocumento;
            }

            // Save invoice history
            String origem = nfse.getUpload().getUsuario().getNome();
            if (nfse.getUpload().getUsuario().isExterno()) origem = "Fornecedor: " + origem;
            nfSeService.saveNFSeHistorico(
                    saved.getId(),
                    observacaoDocumento,
                    origem,
                    nfse.getDhRecepcao(),
                    nfse.getCaminhoPDF()
            );

            // Indicates that the upload is an invoice correction letter.
            upload.setObservacao(observacaoDocumento);
            uploadService.saveUploadData(upload);

            return true;
        }

        // ❌ Nota duplicada
        MensagemEntity msg = mensagemService.get("211");

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDhRecepcao().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(buildUploadMessage(saved.getMensagem(), saved.getObservacao(), descricao));
        upload.setOrdemServico(saved.getOrdemServico());
        upload.setOrdemServicoLinha(saved.getOrdemServicoLinha());
        upload.setDhPrevisaoPagamento(saved.getDhPrevisaoPagamento());
        upload.setProtocolo(saved.getProtocoloRecepcao());
        upload.setIndEditar("N");
        upload.setIndExcluir("S");
        upload.setEditable(false);


        uploadService.saveUploadData(upload);
        return true;
    }

    private void salvarNovaNFSe(NFSeEntity nfse,
                                UploadEntity upload,
                                AgenteEntity prestador,
                                EstabelecimentoEntity estabelecimento) {

        try {
            if (!isEnableToSend(estabelecimento, nfse, upload)) return;

            uploadService.copyNFSeToTomador(nfse);

            nfse.setStatus(upload.getSituacao());
            nfse.setObservacao(upload.getObservacao());
            nfse.setCaminhoPDF(nfse.getCaminhoPDF().replace("upload/", ""));

            // Código LC116
            if (nfse.getServicoLC116() == null && nfse.getServico() != null) {
                nfse.setServicoLC116(
                        servicoService.getCodigoServicoLC116(
                                nfse.getMunicipio().getCodigo(),
                                nfse.getServico()
                        )
                );
            }

            if (isDocumentOutOfDate(
                    estabelecimento,
                    prestador,
                    nfse.getDhEmissao().toLocalDate(),
                    nfse.getDhRecepcao().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                nfse.setStatus(UploadStatus.REJECTED);
                nfse.setMensagem(msg);
                nfse.setIndBaixado("S");
                nfse.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(
                        nfse.getMensagem(),
                        nfse.getObservacao(),
                        null
                ));
            }

            nfSeService.saveNFSe(nfse);

            // Histórico
            String origem = upload.getUsuario().getNome();
            if (upload.getUsuario().isExterno()) {
                origem = "Fornecedor: " + origem;
            }

            nfSeService.saveNFSeHistorico(
                    nfse.getId(),
                    "Carga no Portal",
                    origem,
                    nfse.getDhRecepcao(),
                    null
            );

            executeAdditionalQuery(nfse);

        } catch (Exception e) {
            log.error("Erro ao salvar NFSe", e);

            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMap(nfse, upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");

            prestador = null;
            estabelecimento = null;

            nfse.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setAgente(prestador);
        upload.setCliente(estabelecimento);
        upload.setProtocolo(nfse.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private GuiasEntity criarGuiaBase(UploadEntity upload) {
        GuiasEntity guia = new GuiasEntity();

        guia.setUpload(upload);
        guia.setStatus(UploadStatus.RECEIVED);
        guia.setDataUpload(upload.getDataEnvio());
        guia.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));

        return guia;
    }


    private void salvarArrecadadorSeNaoExiste(AgenteEntity arrecadador) {
        if (arrecadador.getId() == null) return;

        Optional<AgenteEntity> existente =
                arrecadadorService.findById(arrecadador.getId());

        AgenteEntity agente;

        if (existente.isPresent()) {
            agente = existente.get();
        } else {
            log.info("Arrecadador não existe, salvando...");
            agente = arrecadador;
        }

        agente.setIndArrecadador("S");

        arrecadadorService.save(agente);
    }

    private void salvarFornecedorSeNaoExiste(AgenteEntity fornecedor) {
        if (fornecedor.getId() == null) return;

        Optional<AgenteEntity> existente = prestadorService.findById(fornecedor.getId());
        AgenteEntity agente;

        if (existente.isPresent()) {
            agente = existente.get();
        } else {
            log.info("Fornecedor não existe, salvando...");
            agente = fornecedor;
        }

        agente.setIndPrestador("S");

        prestadorService.save(agente);
    }

    private void preencherUploadComGuia(UploadEntity upload,
                                        GuiasEntity guia,
                                        AgenteEntity arrecadador,
                                        EstabelecimentoEntity estabelecimento) {

        upload.setAgente(arrecadador);
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(guia.getNumeroGuia());
        if (guia.getDataDocumento() != null) {
            upload.setDataEmissao(guia.getDataDocumento().atStartOfDay());
        }
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("Guia");

        // Nome do PDF
        String numeroDocumento = guia.getNumeroGuia().replaceAll("/", "_");

        guia.setCaminhoPDF(
                "guia_" + arrecadador.getId() + "_" +
                        StringUtils.leftPad(numeroDocumento, 9, "0") + ".pdf"
        );
    }

    private boolean processarDuplicidadeGuia(GuiasEntity guia,
                                             UploadEntity upload,
                                             AgenteEntity arrecadador,
                                             EstabelecimentoEntity estabelecimento) {

        GuiasFilter filter = new GuiasFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setArrecadador(arrecadador.getId());
        filter.setNumeroGuia(guia.getNumeroGuia());
        filter.setBuscaExata(true);

        List<GuiasEntity> existentes = guiasService.search(filter);

        if (existentes.isEmpty()) return false;

        GuiasEntity saved = existentes.get(0);

        // ❌ Nota duplicada
        MensagemEntity msg = mensagemService.get("211");

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDataUpload().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);

        return true;
    }

    private FaturaEntity criarFaturaBase(UploadEntity upload) {
        FaturaEntity fatura = new FaturaEntity();
        fatura.setUpload(upload);
        fatura.setStatus(UploadStatus.RECEIVED);
        fatura.setDataUpload(upload.getDataEnvio());
        fatura.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));
        return fatura;
    }

    private void preencherUploadComFatura(UploadEntity upload,
                                          FaturaEntity fatura,
                                          AgenteEntity fornecedor,
                                          EstabelecimentoEntity estabelecimento) {
        upload.setAgente(fornecedor);
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(fatura.getNumeroFatura());
        upload.setDataEmissao(fatura.getDataEmissao().atStartOfDay());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("Fatura");

        fatura.setMensagem(null);
        String numeroFatura = fatura.getNumeroFatura().replaceAll("/", "_");
        fatura.setCaminhoPDF(
                "fatura_" + fornecedor.getId() + "_" +
                        StringUtils.leftPad(numeroFatura, 9, "0") + ".pdf"
        );
    }

    private boolean processarDuplicidadeFatura(FaturaEntity fatura,
                                               UploadEntity upload,
                                               AgenteEntity fornecedor,
                                               EstabelecimentoEntity estabelecimento) {
        FaturaFilter filter = new FaturaFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setFornecedor(fornecedor.getId());
        filter.setNumeroFatura(fatura.getNumeroFatura());
        filter.setBuscaExata(true);

        List<FaturaEntity> existentes = faturaRepository.search(filter);
        if (existentes.isEmpty()) return false;

        FaturaEntity saved = existentes.get(0);
        MensagemEntity msg = mensagemService.get("211");

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDataUpload().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);
        return true;
    }


    private void salvarNovaFatura(FaturaEntity fatura,
                                  UploadEntity upload,
                                  AgenteEntity fornecedor,
                                  EstabelecimentoEntity estabelecimento) {
        try {
            uploadService.copyFaturaToFaturaBucket(fatura);

            fatura.setStatus(upload.getSituacao());
            fatura.setCaminhoPDF(fatura.getCaminhoPDF().replace("upload/", ""));

            // Validação de prazo
            if (isDocumentOutOfDate(
                    estabelecimento,
                    fornecedor,
                    fatura.getDataEmissao(),
                    fatura.getDataUpload().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                fatura.setStatus(UploadStatus.REJECTED);
                fatura.setMensagem(msg);
//                fatura.setIndBaixado("S");
//                fatura.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(fatura.getMensagem(),
                        null,
                        null
                ));
            }
            faturaService.saveFatura(fatura);

            String origem = upload.getUsuario().getNome();
            if (upload.getUsuario().isExterno()) {
                origem = "Fornecedor: " + origem;
            }

            faturaService.saveFaturaHistorico(
                    fatura.getId(),
                    "Carga no Portal",
                    origem,
                    LocalDateTime.now()
            );
        } catch (Exception e) {
            log.error("Erro ao salvar fatura", e);
            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapDocs(upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");
            upload.setAgente(null);
            upload.setCliente(null);
            fatura.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setProtocolo(fatura.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private NotaCobrancaEntity criarNotaCobrancaBase(UploadEntity upload) {
        NotaCobrancaEntity nota = new NotaCobrancaEntity();
        nota.setUpload(upload);
        nota.setStatus(UploadStatus.RECEIVED);
        nota.setDataUpload(upload.getDataEnvio());
        nota.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));
        return nota;
    }

    private void preencherUploadComNotaCobranca(UploadEntity upload,
                                                NotaCobrancaEntity nota,
                                                AgenteEntity fornecedor,
                                                EstabelecimentoEntity estabelecimento) {
        upload.setAgente(fornecedor);
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(nota.getNumeroNota());
        upload.setDataEmissao(nota.getDataEmissao().atStartOfDay());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("Nota de Cobrança");

        nota.setMensagem(null);
        nota.setCaminhoPDF(UploadService.buildNotaCobrancaCaminhoPdf(fornecedor.getId(), nota.getNumeroNota()));
    }

    private boolean processarDuplicidadeNotaCobranca(NotaCobrancaEntity nota,
                                                     UploadEntity upload,
                                                     AgenteEntity fornecedor) {
        NotaCobrancaFilter filter = new NotaCobrancaFilter();
        filter.setFornecedor(fornecedor.getId());
        filter.setNumeroNota(nota.getNumeroNota());
        filter.setBuscaExata(true);

        List<NotaCobrancaEntity> existentes = notaCobrancaRepository.search(filter);
        if (existentes.isEmpty()) return false;

        NotaCobrancaEntity saved = existentes.get(0);
        MensagemEntity msg = mensagemService.get(CODIGO_FATURA_DUPLICADA);

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDataUpload().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);
        return true;
    }

    private void salvarNovaNotaCobranca(NotaCobrancaEntity nota,
                                        List<NotaCobrancaItemEntity> itens,
                                        UploadEntity upload,
                                        AgenteEntity fornecedor,
                                        EstabelecimentoEntity estabelecimento) {
        try {
            uploadService.copyNotaCobrancaToBucket(nota);

            // Validação de prazo
            if (isDocumentOutOfDate(
                    estabelecimento,
                    fornecedor,
                    nota.getDataEmissao(),
                    nota.getDataUpload().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                nota.setStatus(UploadStatus.REJECTED);
                nota.setMensagem(msg);
//                nota.setIndBaixado("S");
//                nota.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(nota.getMensagem(),
                        null,
                        null
                ));
            }
            notaCobrancaService.saveNotaCobranca(nota);

            for (NotaCobrancaItemEntity item : itens) {
                item.setNotaId(nota.getId());
            }
            notaCobrancaService.saveItens(itens);

            String origem = upload.getUsuario().getNome();
            Integer origemUsuarioId = upload.getUsuario().getId();
            if (upload.getUsuario().isExterno()) {
                origem = "Fornecedor: " + origem;
            }

            notaCobrancaService.saveNotaCobrancaHistorico(
                    nota.getId(),
                    "Carga no Portal",
                    origem,
                    LocalDateTime.now()
            );
        } catch (Exception e) {
            log.error("Erro ao salvar nota de cobranca", e);
            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapDocs(upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");
            upload.setAgente(null);
            upload.setCliente(null);
            nota.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setProtocolo(nota.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private EstabelecimentoCadastroResult validarOuCriarEstabelecimentoFatura(UploadEntity upload,
                                                                              EstabelecimentoEntity estabelecimento) {
        if (estabelecimento.getId() == null || estabelecimento.getId().isBlank()) {
            log.warn("Fatura rejeitada uploadId={}: cliente/CNPJ não extraído (estabelecimento id em branco)", upload.getId());
            rejectUpload(upload, "Documento não reconhecido como fatura válida");
            return new EstabelecimentoCadastroResult(null, false);
        }

        Optional<EstabelecimentoEntity> optional = estabelecimentoService.findById(estabelecimento.getId());
        if (optional.isPresent()) {
            EstabelecimentoEntity estabelecimentoDB = optional.get();
            if (estabelecimentoDB.getEmpresaId() != null) {
                String razaoSocial = empresaService.getById(estabelecimentoDB.getEmpresaId()).getNome();
                upload.setRazaoSocial(razaoSocial);
            } else {
                upload.setRazaoSocial(estabelecimentoDB.getNome());
            }
            upload.setCliente(estabelecimentoDB);
            return new EstabelecimentoCadastroResult(estabelecimentoDB, false);
        }

        EstabelecimentoEntity novoEstabelecimento = new EstabelecimentoEntity();
        novoEstabelecimento.setId(estabelecimento.getId());
        novoEstabelecimento.setNome(
                (estabelecimento.getNome() == null || estabelecimento.getNome().isBlank())
                        ? estabelecimento.getId()
                        : estabelecimento.getNome()
        );
        novoEstabelecimento.setEmpresaId(null);
        novoEstabelecimento = estabelecimentoService.save(novoEstabelecimento);

        upload.setRazaoSocial(novoEstabelecimento.getNome());
        upload.setCliente(novoEstabelecimento);
        return new EstabelecimentoCadastroResult(novoEstabelecimento, true);
    }

    private void salvarNovaGuia(GuiasEntity guias,
                                UploadEntity upload,
                                AgenteEntity arrecadador,
                                EstabelecimentoEntity estabelecimento
    ) {

        try {
            uploadService.copyGuiaToContribuinte(guias);

            guias.setStatus(upload.getSituacao());
            guias.setCaminhoPDF(guias.getCaminhoPDF().replace("upload/", ""));

            // Validação de prazo
            if (isDocumentOutOfDate(
                    estabelecimento,
                    arrecadador,
                    guias.getDataDocumento(),
                    guias.getDataUpload().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                guias.setStatus(UploadStatus.REJECTED);
                guias.setMensagem(msg);
                guias.setIndBaixado("S");
                guias.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(
                        guias.getMensagem(),
                        null,
                        null
                ));
            }

            guiasService.saveGuias(guias);

            // Histórico
            String origem = upload.getUsuario().getNome();
            if (upload.getUsuario().isExterno()) {
                origem = "Arrecadador: " + origem;
            }

            guiasService.saveGuiasHistorico(
                    guias.getId(),
                    "Carga no Portal",
                    origem,
                    LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Erro ao salvar guia", e);

            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapDocs(upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");

            upload.setAgente(null);
            upload.setCliente(null);
            guias.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setProtocolo(guias.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private NotaDebitoEntity criarNotaDebitoBase(UploadEntity upload) {
        NotaDebitoEntity notaDebito = new NotaDebitoEntity();

        notaDebito.setUpload(upload);
        notaDebito.setStatus(UploadStatus.RECEIVED);
        notaDebito.setDataUpload(upload.getDataEnvio());
        notaDebito.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));

        return notaDebito;
    }

    private void preencherUploadComNotaDebito(UploadEntity upload,
                                              NotaDebitoEntity notaDebito,
                                              AgenteEntity fornecedor,
                                              EstabelecimentoEntity estabelecimento) {

        upload.setAgente(fornecedor);
        upload.setCliente(estabelecimento);
        upload.setNumeroNota(notaDebito.getNumeroNota());
        if (notaDebito.getDhEmissao() != null) {
            upload.setDataEmissao(notaDebito.getDhEmissao().atStartOfDay());
        }
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);
        upload.setTipoDoc("Nota de Débito");

        // Nome do PDF
        String numeroDocumento = notaDebito.getNumeroNota().replaceAll("/", "_");

        notaDebito.setCaminhoPDF(
                "notaDebito_" + fornecedor.getId() + "_" +
                        StringUtils.leftPad(numeroDocumento, 9, "0") + ".pdf"
        );
    }

    private boolean processarDuplicidadeNotaDebito(NotaDebitoEntity notaDebito,
                                                   UploadEntity upload,
                                                   AgenteEntity fornecedor,
                                                   EstabelecimentoEntity estabelecimento) {

        NotaDebitoFilter filter = new NotaDebitoFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setFornecedor(fornecedor.getId());
        filter.setNumeroNota(notaDebito.getNumeroNota());
        filter.setBuscaExata(true);

        List<NotaDebitoEntity> existentes = notaDebitoService.search(filter);

        if (existentes.isEmpty()) return false;

        NotaDebitoEntity saved = existentes.get(0);

        // ❌ Nota duplicada
        MensagemEntity msg = mensagemService.get("211");

        String descricao = msg.getCodigo() + " - " +
                msg.getDescricao().replace(
                        "{0}",
                        saved.getDataUpload().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);

        return true;
    }

    private void salvarNovaNotaDebito(NotaDebitoEntity notaDebito,
                                      UploadEntity upload,
                                      AgenteEntity fornecedor,
                                      EstabelecimentoEntity estabelecimento
    ) {

        try {
            uploadService.copyNotaDebitoToCliente(notaDebito);

            notaDebito.setStatus(upload.getSituacao());
            notaDebito.setCaminhoPDF(notaDebito.getCaminhoPDF().replace("upload/", ""));

            if (isDocumentOutOfDate(
                    estabelecimento,
                    fornecedor,
                    notaDebito.getDhEmissao(),
                    notaDebito.getDataUpload().toLocalDate(),
                    empresaEstabelecimentoPrestadorRepository
            )) {
                MensagemEntity msg = mensagemService.get("207");

                notaDebito.setStatus(UploadStatus.REJECTED);
                notaDebito.setMensagem(msg);
                notaDebito.setIndBaixado("S");
                notaDebito.setIndIntegrado("S");

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
                upload.setObservacao(buildUploadMessage(
                        notaDebito.getMensagem(),
                        null,
                        null
                ));
            }

            notaDebitoService.saveNotaDebito(notaDebito);

            // Histórico
            String origem = upload.getUsuario().getNome();
            if (upload.getUsuario().isExterno()) {
                origem = "Fornecedor: " + origem;
            }

            notaDebitoService.saveNotaDebitoHistorico(
                    notaDebito.getId(),
                    "Carga no Portal",
                    origem,
                    LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Erro ao salvar nota de debito", e);

            sendEmail("Erro no processamento do arquivo pdf", getStringObjectMapDocs(upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setRazaoSocial(null);
            upload.setNumeroNota(null);
            upload.setObservacao(null);
            upload.setIndExcluir("N");

            upload.setAgente(null);
            upload.setCliente(null);
            notaDebito.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", upload);
        upload.setProtocolo(notaDebito.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }


    private EstabelecimentoEntity validarEstabelecimento(UploadEntity upload,
                                                         EstabelecimentoEntity estabelecimento) {

        Optional<EstabelecimentoEntity> optional =
                estabelecimentoService.findById(estabelecimento.getId());

        if (optional.isEmpty()) {
            MensagemEntity msg = mensagemService.get("003");

            upload.setSituacao(UploadStatus.REJECTED);
            upload.setMensagem(msg);
            upload.setObservacao(
                    msg.getCodigo() + " - " + msg.getDescricao() +
                            estabelecimento.getId() + "/" + estabelecimento.getNome()
            );
            upload.setCliente(null);

            uploadService.saveUploadData(upload);
            return null;
        }

        EstabelecimentoEntity estabelecimentoDB = optional.get();

        // 🔥 Aqui resolve o problema do empresaId
        String razaoSocial = empresaService
                .getById(estabelecimentoDB.getEmpresaId())
                .getNome();

        upload.setRazaoSocial(razaoSocial);

        return estabelecimentoDB;
    }

    private static Map<String, Object> getStringObjectMapUpload(UploadEntity uploadEntity, String comment) {
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("upload_file", uploadEntity.getNomeArquivo());
        templateModel.put("upload_id", uploadEntity.getId());
        templateModel.put("erro", comment);
        return templateModel;
    }

    private static Map<String, Object> getStringObjectMap(NFSeEntity nfse, UploadEntity uploadEntity, String comment) {
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("municipio", nfse.getMunicipio() != null ? nfse.getMunicipio().getNome() : "Indefinido");
        templateModel.put("uf", nfse.getMunicipio() != null ? nfse.getMunicipio().getUf() : "Indefinido");
        templateModel.put("codigo_ibge", nfse.getMunicipio() != null ? nfse.getMunicipio().getCodigo() : "Indefinido");
        templateModel.put("upload_file", uploadEntity.getNomeArquivo());
        templateModel.put("upload_id", uploadEntity.getId());
        templateModel.put("erro", comment);
        return templateModel;
    }

    private static Map<String, Object> getStringObjectMapDocs(UploadEntity uploadEntity, String comment) {
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("upload_file", uploadEntity.getNomeArquivo());
        templateModel.put("upload_id", uploadEntity.getId());
        templateModel.put("erro", comment);
        return templateModel;
    }



    private void executeAdditionalQuery(NFSeEntity nfse) {
        if (nfse.isDanfse()) {

            nfse.setIndBaixado("S");
            nfse.setIndIntegrado("S");
            nfSeService.saveNFSe(nfse);

            Map<String,Object> headers = new HashMap<>();
            headers.put("nfse_id", nfse.getId().toString());
            headers.put("upload_id", nfse.getUpload().getId().toString());

            textractAdditionalQueryPublisher.publish(
                    TEXTRACT_QUERY_NACIONAL,
                    headers
            );
            return;
        }

        MunicipioEntity municipio = municipioService.get(nfse.getMunicipio().getCodigo());

        if (municipio.getTextractQuery() != null) {
            // Do not allow integration of the invoice
            nfse.setIndBaixado("S");
            nfse.setIndIntegrado("S");
            nfSeService.saveNFSe(nfse);

            // Send to Textract queue
            Map<String,Object> headers = new HashMap<>();
            headers.put("nfse_id", nfse.getId().toString());
            headers.put("upload_id", nfse.getUpload().getId().toString());

            textractAdditionalQueryPublisher.publish(municipio.getTextractQuery(), headers);
        }
    }

    private boolean isEnableToSend(EstabelecimentoEntity estabelecimento, NFSeEntity nfse, UploadEntity uploadEntity) {
        // Verifica se a empresa licenciou o município
        EmpresaEntity empresa = empresaService.getById(estabelecimento.getEmpresaId());
        List<MunicipioEntity> municipioEntityList = empresa.getMunicipio();
        boolean municipioLicenciado = false;
        if (municipioEntityList != null) {
            for (MunicipioEntity element : municipioEntityList) {
                if (element.getCodigo().equals(nfse.getMunicipio().getCodigo())) {
                    municipioLicenciado = true;
                    break;
                }
            }
        }
        if (!municipioLicenciado) {
            MensagemEntity msg = mensagemService.get("002");

            log.info("Documento ID:{} - Arquivo:{} - {}", uploadEntity.getId(), uploadEntity.getNomeArquivo(), msg.getDescricao());

            uploadEntity.setSituacao(UploadStatus.WAITING);
            uploadEntity.setMensagem(msg);
            uploadEntity.setObservacao(msg.getCodigo() + " - " + msg.getDescricao());
            uploadEntity.setIndExcluir("N");
            uploadService.saveUploadData(uploadEntity);

            // Send e-mail to support 1by1
            Map<String, Object> templateModel = getStringObjectMap(nfse, uploadEntity, msg.getDescricao());
            sendEmail("Prefeitura não habilitada", templateModel);

            return false;
        }
        return true;
    }

    private boolean isDocumentOutOfDate(EstabelecimentoEntity estabelecimento,
                                        AgenteEntity agente,
                                        LocalDate dataEmissao,
                                        LocalDate dataUpload,
                                        EmpresaEstabelecimentoPrestadorRepository repository) {

        EmpresaEstabelecimentoPrestadorEntity vinculo =
                repository.findByEmpresaAndEstabelecimentoAndPrestador(
                        estabelecimento.getEmpresaId(),
                        estabelecimento.getId(),
                        agente.getId()
                );

        if (vinculo == null) {
            vinculo = new EmpresaEstabelecimentoPrestadorEntity();
            vinculo.setId(UUID.randomUUID().toString());
            vinculo.setEmpresa(estabelecimento.getEmpresaId());
            vinculo.setEstabelecimento(estabelecimento.getId());
            vinculo.setPrestador(agente.getId());
            vinculo.setUploadBloqueado(true);
            repository.save(vinculo);
        }

        if (!vinculo.isUploadBloqueado()) return false;

        String[] time = estabelecimento.getHora().split(":");
        int hour = Integer.parseInt(time[0]);
        int minute = Integer.parseInt(time[1]);

        int adjustedDay = adjustDayOfMonth(LocalDateTime.now(), Integer.parseInt(estabelecimento.getDia()));

        LocalDateTime limitDate = LocalDateTime.of(
                LocalDateTime.now().getYear(),
                LocalDateTime.now().getMonth(),
                adjustedDay,
                hour,
                minute
        );

        if (dataEmissao == null) throw new RuntimeException("Data de emissao nula.");

        return dataUpload.toEpochDay() > limitDate.toLocalDate().toEpochDay() ||
                dataEmissao.toEpochDay() < LocalDate.now().withDayOfMonth(1).toEpochDay();
    }

    private int getLastDayOfMonth(LocalDateTime localDateTime) {
        YearMonth yearMonth = YearMonth.of(localDateTime.getYear(), localDateTime.getMonth());

        return yearMonth.atEndOfMonth().getDayOfMonth();
    }

    private int adjustDayOfMonth(LocalDateTime localDateTime, int dayOfMonth) {
        int lastDayOfMonth = getLastDayOfMonth(localDateTime);

        // Return the last day of the month if the day does not exist
        return Math.min(dayOfMonth, lastDayOfMonth);
    }

    private void rejectUpload(UploadEntity upload, String motivo) {
        MensagemEntity msg = mensagemService.get("001");

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(motivo);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);
    }

    private String buildUploadMessage(MensagemEntity mensagemEntity,
                                      String observacao, String additionalMessage) {
        String mensagem = null;

        if (mensagemEntity != null) {
            mensagem = mensagemEntity.getCodigo() + " - " + mensagemEntity.getDescricao();
        }

        if (observacao != null && !observacao.isEmpty()) {
            mensagem = mensagem != null ? mensagem + " " + observacao : observacao;
        }

        if (additionalMessage != null && !additionalMessage.isEmpty()) {
            mensagem = mensagem != null ? mensagem + " " + additionalMessage : additionalMessage;
        }

        return mensagem;
    }

    private void sendEmail(String subject, Map<String, Object> templateModel){
        try {
            emailSenderService.sendMessageUsingThymeleafTemplate(
                    "suporte.rec4doc@1by1.com.br",
                    "Rec4DOC - Ambiente: " + environment.toUpperCase() + " - " + subject,
                    "suporte-erro-processamento",
                    templateModel);
        } catch (MessagingException e) {
            log.error(e.toString());
            throw new RuntimeException(e);
        }
    }

    private String checkNfseData(NFSeEntity nfSe) {
        Pattern pattern;

        StringBuilder comment = new StringBuilder();

        //Check codigo verificação
        if (nfSe.getCodigoVerificacao() == null || nfSe.getCodigoVerificacao().isEmpty()) {
            comment.append("Código verificação - Erro na leitura: nulo; ");
        }

        //Check number
        if (nfSe.getNumeroNota() == null || nfSe.getNumeroNota().isEmpty()) {
            comment.append("Numero - Erro na leitura: nulo; ");
        } else {
            pattern = Pattern.compile("^[0-9]([0-9/]{0,14}$)");
            if (!pattern.matcher(nfSe.getNumeroNota()).matches()) {
                comment.append("Numero - Erro na leitura: ").append(nfSe.getNumeroNota()).append("; ");
            }
        }

        //Check cnpj prestador
        if (nfSe.getPrestador() == null || nfSe.getPrestador().isEmpty()) {
            comment.append("CNPJ prestador - Erro na leitura: nulo; ");
        } else {
            pattern = Pattern.compile("([0-9]{14}$)");
            if (!pattern.matcher(nfSe.getPrestador()).matches()) {
                comment.append("CNPJ prestador - Erro na leitura: ").append(nfSe.getPrestador()).append("; ");
            }
        }

        //Check cnpj tomador
        if (nfSe.getEstabelecimento() == null || nfSe.getEstabelecimento().isEmpty()) {
            comment.append("CNPJ tomador - Erro na leitura: nulo; ");
        } else {
            pattern = Pattern.compile("([0-9]{14}$)");
            if (!pattern.matcher(nfSe.getEstabelecimento()).matches()) {
                comment.append("CNPJ tomador - Erro na leitura: ").append(nfSe.getEstabelecimento()).append("; ");
            }
        }

        //Check data emissao
        if (nfSe.getDhEmissao() == null) {
            comment.append("Data emissão - Erro na leitura: nulo; ");
        }

        //Check codigo serviço
        if (nfSe.getServico() == null || nfSe.getServico().isEmpty()) {
            comment.append("Código serviço - Erro na leitura: nulo; ");
        } else {
            pattern = Pattern.compile("([0-9][.][0-9]{2}|[0-9]{2}[.][0-9]{2}|[0-9]{2}[.][0-9]{2}[.][0-9]{2}|[0-9]{3,15})");
            if (!pattern.matcher(nfSe.getServico()).matches()) {
                comment.append("Código serviço - Erro na leitura: ").append(nfSe.getServico()).append("; ");
            }
        }

        //Check aliquota iss
        if (nfSe.getValorIss() > 0) {
            if (nfSe.getAliqIss() == 0) {
                comment.append("Alíquota de ISS - Erro na leitura: alíquota 0.00% e valor ISS R$").append(nfSe.getValorIss()).append("; ");
            }
        }

        //Check valor nota
        if (nfSe.getValorNota() == 0) {
            comment.append("Valor da nota - Erro na leitura: valor R$0.00");
        }

        return comment.length() > 0 ? comment.toString() : null;
    }
}
