package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.BoletoFilter;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.*;
import br.com.onebyone.auto4doc.util.Generator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.mail.MessagingException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.NFSeHandler.handleInvoiceInformation;
import br.com.onebyone.auto4doc.messaging.handlerBoletos.BoletoHandler;

@Slf4j
@Component
public class TextractHandler {
    private static final String TEXTRACT_QUERY_NACIONAL = "{\"Queries\": [{\"Text\": \"IRRF\", \"Alias\": \"irrf\"}, {\"Text\":\"Contribuicao Previdenciaria - Retida\", \"Alias\":\"inss\" }, {\"Text\": \"Contribuicoes Sociais - Retidas\", \"Alias\": \"pcc\"}, {\"Text\": \"PIS - Debito\", \"Alias\": \"pis\"}, {\"Text\": \"COFINS - Debito\", \"Alias\": \"cofins\"}]}";
    private static final Pattern BOLETO_LINHA_DIGITAVEL = Pattern.compile("\\d{5}\\.\\d{5}\\s\\d{5}\\.\\d{6}\\s\\d{5}\\.\\d{6}\\s\\d\\s\\d{14}");
    private static final Pattern BOLETO_CODIGO_BARRAS = Pattern.compile("\\d{44}");
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;
    private final NFSeService nfSeService;
    private final UploadService uploadService;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;
    private final EmpresaService empresaService;
    private final ServicoService servicoService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final MunicipioService municipioService;
    private final TextractAdditionalQueryPublisher textractAdditionalQueryPublisher;
    private final BoletoHandler boletoHandler;
    private final BoletoService boletoService;
    private final BeneficiarioService beneficiarioService;

    @Value("${spring.profiles.active}")
    private String environment;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService,
                           EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository,
                           EmpresaService empresaService,
                           ServicoService servicoService,
                           MensagemService mensagemService,
                           EmailSenderService emailSenderService,
                           MunicipioService municipioService,
                           TextractAdditionalQueryPublisher textractAdditionalQueryPublisher,
                           BoletoHandler boletoHandler,
                           BoletoService boletoService,
                           BeneficiarioService beneficiarioService
    ) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
        this.empresaService = empresaService;
        this.servicoService = servicoService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.municipioService = municipioService;
        this.textractAdditionalQueryPublisher = textractAdditionalQueryPublisher;
        this.boletoHandler = boletoHandler;
        this.boletoService = boletoService;
        this.beneficiarioService = beneficiarioService;
    }

    private String detectDocumentType(String content) {
        if (content == null || content.isEmpty()) return "UNKNOWN";

        String normalized = content.toUpperCase();

        // NFSE
        if (normalized.contains("NOTA FISCAL") ||
                normalized.contains("NFS-E") ||
                normalized.contains("CODIGO DE VERIFICACAO") ||
                normalized.contains("PRESTADOR") ||
                normalized.contains("TOMADOR")) {

            return "NFSE";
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

        try {
            switch (documentType) {
                case "BOLETO":
                    handleBoleto(content, uploadEntity);
                    break;

                case "NFSE":
                    handleNFSe(content, uploadEntity);
                    break;

                default:
                    rejectUpload(uploadEntity, "Tipo de documento não identificado");
            }

        } catch (Exception e) {
            log.error("Erro inesperado", e);
            rejectUpload(uploadEntity, "Erro no processamento");
        }
    }

    private void handleBoleto(String content, UploadEntity upload) {

        log.info("Processando BOLETO");

        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        BoletoEntity boleto = criarBoletoBase(upload);
        BeneficiarioEntity beneficiario = new BeneficiarioEntity();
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

        salvarBeneficiarioSeNaoExiste(beneficiario);

        preencherUploadComBoleto(upload, boleto, beneficiario, estabelecimento);

        if (!validarEstabelecimento(upload, estabelecimento)) return;

        if (processarDuplicidadeBoleto(boleto, upload, beneficiario, estabelecimento)) return;

        salvarNovoBoleto(boleto, upload);
    }

    private void handleNFSe(String content, UploadEntity upload) {

        log.info("Processando NFSE");

        PrestadorEntity prestador = new PrestadorEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NFSeEntity nfse = criarNFSeBase(upload);

        try {
            if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {
                rejectUpload(upload, "Erro ao ler NFSe");
                return;
            }
        } catch (TextractHandlerException e) {
            log.error("Erro ao extrair dados da NFSe", e);
            rejectUpload(upload, "Erro ao processar NFSe");
            return;
        }

        validarNFSe(nfse, upload);

        salvarPrestadorSeNaoExiste(prestador);

        preencherUploadComNFSe(upload, nfse, prestador, estabelecimento);

        if (!validarEstabelecimento(upload, estabelecimento)) return;

        if (processarDuplicidadeOuCCe(nfse, upload, prestador, estabelecimento)) return;

        salvarNovaNFSe(nfse, upload, prestador, estabelecimento);
    }

    private BoletoEntity criarBoletoBase(UploadEntity upload) {
        BoletoEntity boleto = new BoletoEntity();

        boleto.setUpload(upload);
        boleto.setStatus(UploadStatus.RECEIVED);
        boleto.setDataUpload(upload.getDataEnvio());
        boleto.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));

        return boleto;
    }


    private void salvarBeneficiarioSeNaoExiste(BeneficiarioEntity beneficiario) {
        if (beneficiario.getId() == null) return;

        Optional<BeneficiarioEntity> existente = beneficiarioService.findById(beneficiario.getId());

        if (existente.isEmpty()) {
            log.info("Beneficiario não existe, salvando...");
            beneficiarioService.save(beneficiario);
        }
    }

    private void preencherUploadComBoleto(UploadEntity upload,
                                        BoletoEntity boleto,
                                        BeneficiarioEntity beneficiario,
                                        EstabelecimentoEntity estabelecimento) {

        upload.setBeneficiario(beneficiario);
        upload.setTomador(estabelecimento);
        upload.setNumeroNota(boleto.getNumeroDocumento());
        upload.setDataEmissao(boleto.getDataDocumento().atStartOfDay());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);

        // Nome do PDF
        String numeroDocumento = boleto.getNumeroDocumento().replaceAll("/", "_");

        boleto.setCaminhoPDF(
                "boleto_" + beneficiario.getId() + "_" +
                        StringUtils.leftPad(numeroDocumento, 9, "0") + ".pdf"
        );
    }

    private boolean processarDuplicidadeBoleto(BoletoEntity boleto,
                                              UploadEntity upload,
                                              BeneficiarioEntity beneficiario,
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
                                  UploadEntity upload
    ) {

        try {
            uploadService.copyBoletoToPagador(boleto);

            boleto.setStatus(upload.getSituacao());
            boleto.setCaminhoPDF(boleto.getCaminhoPDF().replace("upload/", ""));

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

            sendEmail("Erro no processamento", getStringObjectMapBoleto(boleto, upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setIndExcluir("N");

            uploadService.saveUploadData(upload);
        }

        upload.setProtocolo(boleto.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
    }

    private void rejectUpload(UploadEntity upload, String motivo) {
        MensagemEntity msg = mensagemService.get("001");

        upload.setSituacao(UploadStatus.REJECTED);
        upload.setMensagem(msg);
        upload.setObservacao(motivo);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);
    }

    private NFSeEntity criarNFSeBase(UploadEntity upload) {
        NFSeEntity nfse = new NFSeEntity();

        nfse.setUpload(upload);
        nfse.setStatus(UploadStatus.RECEIVED);
        nfse.setDhRecepcao(upload.getDataEnvio());
        nfse.setProtocoloRecepcao(Generator.getProtocolNumber(upload.getDataEnvio()));
        nfse.setIndPossuiCce("N");

        return nfse;
    }

    private boolean validarNFSe(NFSeEntity nfse, UploadEntity upload) {
        if (!"S".equals(nfse.getIndPossuiCce())) {
            String erro = checkNfseData(nfse);

            if (erro != null) {
                sendEmail("Erro leitura NFSe", getStringObjectMap(nfse, upload, erro));
                return false;
            }
        }
        return true;
    }

    private void salvarPrestadorSeNaoExiste(PrestadorEntity prestador) {
        if (prestador.getId() == null) return;

        Optional<PrestadorEntity> existente = prestadorService.findById(prestador.getId());

        if (existente.isEmpty()) {
            log.info("Prestador não existe, salvando...");
            prestadorService.save(prestador);
        }
    }

    private void preencherUploadComNFSe(UploadEntity upload,
                                        NFSeEntity nfse,
                                        PrestadorEntity prestador,
                                        EstabelecimentoEntity estabelecimento) {

        upload.setPrestador(prestador);
        upload.setTomador(estabelecimento);
        upload.setNumeroNota(nfse.getNumeroNota());
        upload.setSerieNota(nfse.getSerie());
        upload.setDataEmissao(nfse.getDhEmissao());
        upload.setOrdemServico(nfse.getOrdemServico());
        upload.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
        upload.setSituacao(UploadStatus.RECEIVED);
        upload.setMensagem(null);
        upload.setObservacao(null);

        // Nome do PDF
        String numeroNota = nfse.getNumeroNota().replaceAll("/", "_");

        nfse.setCaminhoPDF(
                "nfse_" + prestador.getId() + "_" +
                        StringUtils.leftPad(numeroNota, 9, "0") + ".pdf"
        );
    }

    private boolean validarEstabelecimento(UploadEntity upload,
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
            upload.setTomador(null);

            uploadService.saveUploadData(upload);
            return false;
        }

        // Atualiza razão social da empresa
        String razaoSocial = empresaService
                .getById(optional.get().getEmpresaId())
                .getNome();

        upload.setRazaoSocial(razaoSocial);

        return true;
    }

    private boolean processarDuplicidadeOuCCe(NFSeEntity nfse,
                                              UploadEntity upload,
                                              PrestadorEntity prestador,
                                              EstabelecimentoEntity estabelecimento) {

        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());
        filter.setBuscaExata(true);

        List<NFSeEntity> existentes = nfSeService.search(filter);

        if (existentes.isEmpty()) return false;

        NFSeEntity saved = existentes.get(0);

        // ✔️ CCe
        if ("S".equals(nfse.getIndPossuiCce())) {

            saved.setIndPossuiCce("S");

            if (nfse.getOrdemServico() != null && !nfse.getOrdemServico().isEmpty()) {
                saved.setOrdemServico(nfse.getOrdemServico());
                saved.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
            }

            nfSeService.saveNFSe(saved);

            // Histórico simples (pode melhorar depois)
            String origem = upload.getUsuario().getNome();
            nfSeService.saveNFSeHistorico(
                    saved.getId(),
                    "Carta de correção recebida",
                    origem,
                    nfse.getDhRecepcao(),
                    null
            );

            upload.setObservacao("CCe processada");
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
        upload.setObservacao(descricao);
        upload.setIndExcluir("S");

        uploadService.saveUploadData(upload);

        return true;
    }

    private void salvarNovaNFSe(NFSeEntity nfse,
                                UploadEntity upload,
                                PrestadorEntity prestador,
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

            // Validação de prazo
            if (isInvoiceOutOfDate(estabelecimento, prestador, nfse)) {
                MensagemEntity msg = mensagemService.get("207");

                nfse.setStatus(UploadStatus.REJECTED);
                nfse.setMensagem(msg);

                upload.setSituacao(UploadStatus.REJECTED);
                upload.setMensagem(msg);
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

            sendEmail("Erro no processamento", getStringObjectMap(nfse, upload, e.getMessage()));

            upload.setSituacao(UploadStatus.PROCESSING);
            upload.setIndExcluir("N");

            uploadService.saveUploadData(upload);
        }

        upload.setProtocolo(nfse.getProtocoloRecepcao());
        uploadService.saveUploadData(upload);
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

    private static Map<String, Object> getStringObjectMapBoleto(BoletoEntity boleto, UploadEntity uploadEntity, String comment) {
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

    private boolean isInvoiceOutOfDate(EstabelecimentoEntity estabelecimento, PrestadorEntity prestador, NFSeEntity nfse) {
        // Verifica se o prestador tem bloqueio
        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                empresaEstabelecimentoPrestadorRepository
                        .findByEmpresaAndEstabelecimentoAndPrestador(
                                estabelecimento.getEmpresaId(),
                                estabelecimento.getId(),
                                prestador.getId()
                        );

        if (empresaEstabelecimentoPrestador == null) {
            empresaEstabelecimentoPrestador = new EmpresaEstabelecimentoPrestadorEntity();
            empresaEstabelecimentoPrestador.setId(UUID.randomUUID().toString());
            empresaEstabelecimentoPrestador.setEmpresa(estabelecimento.getEmpresaId());
            empresaEstabelecimentoPrestador.setEstabelecimento(estabelecimento.getId());
            empresaEstabelecimentoPrestador.setPrestador(prestador.getId());
            empresaEstabelecimentoPrestador.setUploadBloqueado(true);

            empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);
        }

        if (empresaEstabelecimentoPrestador.isUploadBloqueado()) {
            String[] time = estabelecimento.getHora().split(":");
            int hour = Integer.parseInt(time[0]);
            int minute = Integer.parseInt(time[1]);
            // Return the last day of the month if the day does not exist
            int adjustedDayOfMonth = adjustDayOfMonth(LocalDateTime.now(), Integer.parseInt(estabelecimento.getDia()));

            LocalDateTime limitDate = LocalDateTime.of(
                    LocalDateTime.now().getYear(),
                    LocalDateTime.now().getMonth(),
                    adjustedDayOfMonth,
                    hour,
                    minute);

            if (nfse.getDhEmissao() == null) throw new RuntimeException("Data/hora emissao nula.");

            return nfse.getDhRecepcao().toLocalDate().toEpochDay() > limitDate.toLocalDate().toEpochDay() ||
                    nfse.getDhEmissao().toLocalDate().toEpochDay() < LocalDate.now().withDayOfMonth(1).toEpochDay();
        }
        return false;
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

    private String buildUploadMessage(NFSeEntity nfSe, String additionalMessage) {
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

        if (additionalMessage != null && !additionalMessage.isEmpty()) {
            if (mensagem != null) {
                mensagem = mensagem + " " + additionalMessage;
            } else {
                mensagem = additionalMessage;
            }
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
