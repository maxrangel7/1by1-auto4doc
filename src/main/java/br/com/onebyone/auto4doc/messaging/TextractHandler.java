package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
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

        PrestadorEntity prestador = new PrestadorEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NFSeEntity nfse = new NFSeEntity();
        nfse.setStatus(UploadStatus.RECEIVED);
        nfse.setUpload(uploadEntity);
        nfse.setProtocoloRecepcao(Generator.getProtocolNumber(uploadEntity.getDataEnvio()));
        nfse.setDhRecepcao(uploadEntity.getDataEnvio());
        nfse.setDhUltimaAlteracaoPrestador(nfse.getDhRecepcao());
        nfse.setIndPossuiCce("N");
        String documentType = detectDocumentType(content);

        try {
            if ("BOLETO".equals(documentType)) {

                log.info("Documento identificado como BOLETO");

                BoletoEntity boleto = new BoletoEntity();
                BeneficiarioEntity beneficiario = new BeneficiarioEntity();

                boolean processed = BoletoHandler.handleBoletoInformation(
                        content,
                        boleto,
                        beneficiario,
                        estabelecimento
                );

                if (!processed) {
                    MensagemEntity msg = mensagemService.get("001");

                    uploadEntity.setSituacao(UploadStatus.REJECTED);
                    uploadEntity.setMensagem(msg);
                    uploadEntity.setObservacao("Documento não reconhecido como boleto válido");
                    uploadEntity.setIndExcluir("S");

                    uploadService.saveUploadData(uploadEntity);
                    return;
                }

                try {
                    boleto.setUpload(uploadEntity);
                    if (estabelecimento.getId() != null) {
                        boleto.setEstabelecimento(estabelecimento.getId());
                    }

                    if (beneficiario.getId() != null) {

                        Optional<BeneficiarioEntity> existente = beneficiarioService.findById(beneficiario.getId());

                        if (existente.isPresent()) {
                            beneficiario = existente.get(); // usa o que já existe
                        } else {
                            beneficiario = beneficiarioService.save(beneficiario); // salva novo
                        }

                    } else {
                        // se não tem ID, salva direto
                        beneficiario = beneficiarioService.save(beneficiario);
                    }

                    uploadEntity.setBeneficiario(beneficiario);
                    uploadEntity.setTomador(estabelecimento);
                    uploadEntity.setDataEnvio(LocalDateTime.now());
                    uploadEntity.setRazaoSocial(estabelecimento.getNome());
                    uploadEntity.setNumeroNota(boleto.getNumeroDocumento());
                    uploadEntity.setDataEmissao(boleto.getDataDocumento().atStartOfDay());
                    uploadEntity.setSituacao(UploadStatus.RECEIVED);
                    uploadEntity.setMensagem(null);
                    uploadEntity.setObservacao(null);
                    boleto.setStatus(uploadEntity.getSituacao());
                    boleto.setDataUpload(LocalDateTime.now());

                    String numeroDocumento = boleto.getNumeroDocumento().replaceAll("/", "_");
                    boleto.setCaminhoPDF("boleto_" + beneficiario.getId() + "_" + StringUtils.leftPad(numeroDocumento,9, "0") + ".pdf");

                    uploadService.saveUploadData(uploadEntity);

                    boletoService.saveBoleto(boleto);

                    String origem = boleto.getUpload().getUsuario().getNome();
                    boletoService.saveBoletoHistorico(
                            boleto.getId(),
                            "Carga no portal",
                            origem,
                            LocalDateTime.now()
                    );

                    log.info("Boleto salvo com sucesso: {}", boleto.getId());

                } catch (Exception e) {
                    log.error("Erro ao salvar boleto: {}", e.getMessage());

                    MensagemEntity msg = mensagemService.get("001");

                    uploadEntity.setSituacao(UploadStatus.REJECTED);
                    uploadEntity.setMensagem(msg);
                    uploadEntity.setObservacao("Erro ao processar boleto");
                    uploadEntity.setIndExcluir("S");

                    uploadService.saveUploadData(uploadEntity);
                }
                return;
            } else if ("NFSE".equals(documentType)) {

                log.info("Documento identificado como NFSE");

                if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {

                    MensagemEntity msg = mensagemService.get("001");

                    uploadEntity.setSituacao(UploadStatus.REJECTED);
                    uploadEntity.setMensagem(msg);
                    uploadEntity.setObservacao(msg.getCodigo() + " - " + msg.getDescricao());
                    uploadEntity.setIndExcluir("S");

                    uploadService.saveUploadData(uploadEntity);
                    return;
                }

            } else {

                log.warn("Documento não identificado");

                MensagemEntity msg = mensagemService.get("001");

                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setMensagem(msg);
                uploadEntity.setObservacao("Tipo de documento não identificado");
                uploadEntity.setIndExcluir("S");

                uploadService.saveUploadData(uploadEntity);
                return;
            }

        } catch (TextractHandlerException e) {
            MensagemEntity msg = mensagemService.get("001");

            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setMensagem(msg);
            uploadEntity.setObservacao(msg.getCodigo() + " - " + msg.getDescricao());
            uploadEntity.setIndExcluir("S");
            uploadService.saveUploadData(uploadEntity);
            return;
        }
        // Check nfse data - Only invoce
        if (!nfse.getIndPossuiCce().equals("S")) {
            String comment = checkNfseData(nfse);
            if (comment != null) {
                log.error("Erro no leitor - documento: {} / id: {}", nfse.getUpload().getNomeArquivo(),nfse.getUpload().getId());

                Map<String, Object> templateModel = getStringObjectMap(nfse, uploadEntity, comment);
                sendEmail("Erro no processamento do arquivo pdf", templateModel);

                return;
            }
        }

        log.info(nfse.toString());
        log.info(prestador.toString());
        log.info(estabelecimento.toString());

        Optional<PrestadorEntity> optionalPrestador = prestadorService.findById(prestador.getId());
        if (optionalPrestador.isEmpty()) {
            log.info("Prestador não existe");
            prestadorService.save(prestador);
        }

        uploadEntity.setRazaoSocial(estabelecimento.getNome());
        uploadEntity.setPrestador(prestador);
        uploadEntity.setTomador(estabelecimento);
        uploadEntity.setNumeroNota(nfse.getNumeroNota());
        uploadEntity.setSerieNota(nfse.getSerie());
        uploadEntity.setDataEmissao(nfse.getDhEmissao());
        uploadEntity.setOrdemServico(nfse.getOrdemServico());
        uploadEntity.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
        uploadEntity.setSituacao(UploadStatus.RECEIVED);
        uploadEntity.setMensagem(null);
        uploadEntity.setObservacao(null);

        // Change slash to underline
        String numeroNota = nfse.getNumeroNota().replaceAll("/", "_");
        // File name concatenates CNPJ prestador and invoice number
        nfse.setCaminhoPDF("nfse_" + prestador.getId() + "_" + StringUtils.leftPad(numeroNota,9, "0") + ".pdf");

        Optional<EstabelecimentoEntity> optionalEstabelecimento = estabelecimentoService.findById(estabelecimento.getId());
        if (optionalEstabelecimento.isEmpty()) {
            MensagemEntity msg = mensagemService.get("003");

            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setMensagem(msg);
            uploadEntity.setObservacao(msg.getCodigo() + " - " + msg.getDescricao() + estabelecimento.getId() + "/" + estabelecimento.getNome());
            uploadEntity.setTomador(null);
            uploadService.saveUploadData(uploadEntity);
            return;
        } else {
            String razaoSocial = empresaService.getById(optionalEstabelecimento.get().getEmpresaId()).getNome();
            uploadEntity.setRazaoSocial(razaoSocial);
        }
        estabelecimento = optionalEstabelecimento.get();

        // Check if the invoice exists
        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());
        filter.setBuscaExata(true);

        List<NFSeEntity> listInvoices = nfSeService.search(filter);
        if (!listInvoices.isEmpty()) {
            NFSeEntity savedInvoice = listInvoices.get(0);

            // If the new invoice being uploaded is a correction letter.
            if (nfse.getIndPossuiCce().equals("S")) {
                savedInvoice.setIndPossuiCce("S");
                if (nfse.getOrdemServico() != null && (!nfse.getOrdemServico().isEmpty())) {
                    savedInvoice.setOrdemServico(nfse.getOrdemServico());
                    savedInvoice.setOrdemServicoLinha(nfse.getOrdemServicoLinha());
                }
                nfSeService.saveNFSe(savedInvoice);

                // Extract data from bbservacao field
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

                // Save invoice correction letter
                if (tipoDocumento.equals("CARTA_CORRECAO")) {
                    NFSeCCeEntity nfSeCCeEntity = nfSeService.saveNFSeCCe(
                            savedInvoice.getId(),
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
                        savedInvoice.getId(),
                        observacaoDocumento,
                        origem,
                        nfse.getDhRecepcao(),
                        nfse.getCaminhoPDF()
                );

                // Indicates that the upload is an invoice correction letter.
                uploadEntity.setObservacao(observacaoDocumento);
                uploadService.saveUploadData(uploadEntity);
            } else {
                // Reject - invoice already loaded
                MensagemEntity msgPadrao = mensagemService.get("211");
                String descricaoMsgmsgPadrao = msgPadrao.getCodigo() + " - " + msgPadrao.getDescricao().replace("{0}", savedInvoice.getDhRecepcao().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));

                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setMensagem(msgPadrao);
                uploadEntity.setObservacao(buildUploadMessage(savedInvoice, descricaoMsgmsgPadrao));
                uploadEntity.setOrdemServico(savedInvoice.getOrdemServico());
                uploadEntity.setOrdemServicoLinha(savedInvoice.getOrdemServicoLinha());
                uploadEntity.setDhPrevisaoPagamento(savedInvoice.getDhPrevisaoPagamento());
                uploadEntity.setProtocolo(savedInvoice.getProtocoloRecepcao());
                uploadEntity.setIndEditar("N");
                uploadEntity.setIndExcluir("S");
                uploadEntity.setEditable(false);

                uploadService.saveUploadData(uploadEntity);
            }
            return;
        }

        try {
            if (!isEnableToSend(estabelecimento, nfse, uploadEntity)) return;
            log.info("Copiar arquivo de upload para tomador");
            uploadService.copyNFSeToTomador(nfse);
            nfse.setStatus(uploadEntity.getSituacao());
            nfse.setObservacao(uploadEntity.getObservacao());
            nfse.setCaminhoPDF(nfse.getCaminhoPDF().replace("upload/", ""));

            if (nfse.getServicoLC116() == null) {
                log.info("Buscar codigo servico LC116");
                if (nfse.getServico() != null) {
                    nfse.setServicoLC116(servicoService.getCodigoServicoLC116(nfse.getMunicipio().getCodigo(), nfse.getServico()));
                }
            }
            if (isInvoiceOutOfDate(estabelecimento, prestador, nfse)) {
                MensagemEntity msg = mensagemService.get("207");

                nfse.setStatus(UploadStatus.REJECTED);
                nfse.setMensagem(msg);
                nfse.setIndBaixado("S");
                nfse.setIndIntegrado("S");

                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setMensagem(msg);
                uploadEntity.setObservacao(buildUploadMessage(nfse,null));

                uploadEntity.setIndExcluir("N");
            }

            nfSeService.saveNFSe(nfse);

            // Save invoice history
            String origem = nfse.getUpload().getUsuario().getNome();
            if (nfse.getUpload().getUsuario().isExterno()) origem = "Fornecedor: " + origem;
            nfSeService.saveNFSeHistorico(
                    nfse.getId(),
                    "Carga no Portal",
                    origem,
                    nfse.getDhRecepcao(),
                    null
            );

            // Run query in Textract if city requires
            this.executeAdditionalQuery(nfse);
        } catch (Exception e) {
            log.error(e.toString());

            // Send e-mail to support 1by1
            Map<String, Object> templateModel = getStringObjectMap(nfse, uploadEntity, e.toString());
            sendEmail("Erro no processamento do arquivo pdf", templateModel);

            uploadEntity.setSituacao(UploadStatus.PROCESSING);
            uploadEntity.setRazaoSocial(null);
            uploadEntity.setNumeroNota(null);
            uploadEntity.setObservacao(null);
            uploadEntity.setIndExcluir("N");

            prestador = null;
            estabelecimento = null;

            nfse.setProtocoloRecepcao(null);
        }

        log.info("Atualizando status de upload: {}", uploadEntity);
        uploadEntity.setPrestador(prestador);
        uploadEntity.setTomador(estabelecimento);
        uploadEntity.setProtocolo(nfse.getProtocoloRecepcao());
        uploadService.saveUploadData(uploadEntity);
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
