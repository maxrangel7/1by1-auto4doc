package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.*;
import br.com.onebyone.auto4doc.util.Generator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static br.com.onebyone.auto4doc.messaging.handler.NFSeHandler.handleInvoiceInformation;

@Slf4j
@Component
public class TextractHandler {
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;
    private final NFSeService nfSeService;
    private final UploadService uploadService;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;
    private final EmpresaService empresaService;
    private final MunicipioService municipioService;
    private final ServicoService servicoService;

    private final MensagemService mensagemService;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService,
                           EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository,
                           EmpresaService empresaService, MunicipioService municipioService, ServicoService servicoService, MensagemService mensagemService) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
        this.empresaService = empresaService;
        this.municipioService = municipioService;
        //this.textractAdditionalQueryPublisher = textractAdditionalQueryPublisher;
        this.servicoService = servicoService;
        this.mensagemService = mensagemService;
    }

    public void handle(String processId, String content) {
        log.info("Recebendo mensagem " + processId);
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
        nfse.setProtocoloRecepcao(Generator.getProtocolNumber());
        nfse.setDhRecepcao(uploadEntity.getDataEnvio());
        nfse.setDhUltimaAlteracaoPrestador(nfse.getDhRecepcao());
        try {
            if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {
                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setObservacao("Não é um documento fiscal");
                uploadEntity.setIndExcluir("S");
                uploadService.saveUploadData(uploadEntity);
                return;
            }
        } catch (TextractHandlerException e) {
            log.error(e.toString());
            uploadEntity.setSituacao(UploadStatus.WAITING);
            uploadEntity.setObservacao(e.getMessage());
            uploadService.saveUploadData(uploadEntity);
            return;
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
        uploadEntity.setSituacao(UploadStatus.RECEIVED);

        // File name concatenates CNPJ prestador and invoice number
        nfse.setCaminhoPDF("nfse_" + prestador.getId() + "_" + StringUtils.leftPad(nfse.getNumeroNota(),9, "0") + ".pdf");

        Optional<EstabelecimentoEntity> optionalEstabelecimento = estabelecimentoService.findById(estabelecimento.getId());
        if (optionalEstabelecimento.isEmpty()) {
            MensagemEntity mensagem = mensagemService.get("003");

            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao(mensagem.getDescricao() + estabelecimento.getId() + "/" + estabelecimento.getNome());
            uploadEntity.setTomador(null);
            uploadService.saveUploadData(uploadEntity);
            return;
        }
        estabelecimento = optionalEstabelecimento.get();

        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());

        List<NFSeEntity> listInvoices = nfSeService.search(filter);
        if (!listInvoices.isEmpty()) {
            NFSeEntity savedInvoice = listInvoices.get(0);

            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setMensagem(savedInvoice.getMensagem());
            uploadEntity.setObservacao(buildUploadMessage(savedInvoice,
                    "Nota recepcionada em " + savedInvoice.getDhRecepcao().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "."));
            uploadEntity.setOrdemServico(savedInvoice.getOrdemServico());
            uploadEntity.setOrdemServicoLinha(savedInvoice.getOrdemServicoLinha());
            uploadEntity.setDhPrevisaoPagamento(savedInvoice.getDhPrevisaoPagamento());
            uploadEntity.setProtocolo(savedInvoice.getProtocoloRecepcao());
            uploadEntity.setIndEditar("N");
            uploadEntity.setIndExcluir("S");
            uploadEntity.setEditable(false);

            uploadService.saveUploadData(uploadEntity);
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
                MensagemEntity mensagem = mensagemService.get("207");
                nfse.setStatus(UploadStatus.REJECTED);
                nfse.setMensagem(mensagem);
                nfse.setIndBaixado("S");
                nfse.setIndIntegrado("S");

                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setMensagem(mensagem);
                uploadEntity.setObservacao(buildUploadMessage(nfse,null));

                uploadEntity.setIndExcluir("N");
            }

            nfSeService.saveNFSe(nfse);

            // Run query in Textract if city requires
            //this.executeAdditionalQuery(nfse);
        } catch (Exception e) {
            log.error(e.toString());
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Falha ao incluir NFSe, tentar novamente");
            uploadEntity.setIndExcluir("S");
        }

        log.info("Atualizando status de upload: " + uploadEntity);
        uploadEntity.setPrestador(prestador);
        uploadEntity.setTomador(estabelecimento);
        //uploadEntity.setProtocolo(Generator.getProtocolNumber());
        uploadEntity.setProtocolo(nfse.getProtocoloRecepcao());
        uploadService.saveUploadData(uploadEntity);
    }

    private boolean isEnableToSend(EstabelecimentoEntity estabelecimento, NFSeEntity nfse, UploadEntity uploadEntity) {
        // Verifica se a empresa licenciou o município
        EmpresaEntity company = empresaService.getById(estabelecimento.getEmpresaId());
        List<MunicipioEntity> municipioEntityList = company.getMunicipio();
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
            log.info("Leitor não habilitado para a prefeitura.");
            uploadEntity.setSituacao(UploadStatus.WAITING);
            uploadEntity.setObservacao("Leitor não habilitado para a prefeitura.");
            uploadEntity.setIndExcluir("N");
            uploadService.saveUploadData(uploadEntity);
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

            return nfse.getDhRecepcao().toLocalDate().toEpochDay() > limitDate.toLocalDate().toEpochDay() ||
                    nfse.getDhEmissao().toLocalDate().toEpochDay() < LocalDate.now().withDayOfMonth(1).toEpochDay();
        }
        return false;
    }


    public void executeAdditionalQuery(NFSeEntity nfSe){
        // Get the latest from the database
        MunicipioEntity municipio = municipioService.get(nfSe.getMunicipio().getCodigo());
/*
        if (municipio.getTextractQuery() != null) {
            Map<String, Object> messageHeaders = new HashMap<>();
            messageHeaders.put("processId", nfSe.getCaminhoPDF());
            this.textractAdditionalQueryPublisher.publish(municipio.getTextractQuery(), messageHeaders);
        }
*/
    }

    public void handleResultQuery(String notaId, String content) {
        // TODO
        NFSeEntity nfSeEntity = nfSeService.findById(Long.valueOf(notaId));
        nfSeEntity.setValorIrrf(0);
        nfSeEntity.setValorCofins(0);
        nfSeEntity.setValorInss(0);
        nfSeEntity.setValorPis(0);
        nfSeEntity.setValorCsll(0);
        nfSeService.saveNFSe(nfSeEntity);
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
}
