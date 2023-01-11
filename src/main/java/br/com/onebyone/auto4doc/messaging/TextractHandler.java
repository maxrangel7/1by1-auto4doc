package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.EmpresaRepository;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
import br.com.onebyone.auto4doc.service.NFSeService;
import br.com.onebyone.auto4doc.service.PrestadorService;
import br.com.onebyone.auto4doc.service.UploadService;
import br.com.onebyone.auto4doc.util.Generator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final EmpresaRepository empresaRepository;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService,
                           EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository,
                           EmpresaRepository empresaRepository) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
        this.empresaRepository = empresaRepository;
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
        nfse.setDhRecepcao(uploadEntity.getDataEnvio());
        try {
            if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {
                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setObservacao("Não é um documento fiscal");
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
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Estabelecimento não cadastrado");
            uploadService.saveUploadData(uploadEntity);
            return;
        }
        estabelecimento = optionalEstabelecimento.get();

        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());
        if (nfSeService.search(filter).size() > 0) {
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Nota fiscal já recepcionada");
            uploadService.saveUploadData(uploadEntity);
            return;
        }

        Optional<PrestadorEntity> optionalPrestador = prestadorService.findById(prestador.getId());
        if (optionalPrestador.isEmpty()) {
            log.info("Prestador não existe");
            prestadorService.save(prestador);
        }

        try {
            if (!isEnableToSend(prestador, estabelecimento, nfse, uploadEntity)) return;
            log.info("Copiar arquivo de upload para tomador");
            uploadService.copyNFSeToTomador(nfse);
            nfse.setStatus(uploadEntity.getSituacao());
            nfse.setObservacao(uploadEntity.getObservacao());
            nfse.setCaminhoPDF(nfse.getCaminhoPDF().replace("upload/", ""));
            nfSeService.saveNFSe(nfse);
        } catch (Exception e) {
            log.error(e.toString());
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Falha ao incluir NFSe, tentar novamente");
        }

        log.info("Atualizando status de upload: " + uploadEntity);
        uploadEntity.setPrestador(prestador);
        uploadEntity.setTomador(estabelecimento);
        uploadEntity.setProtocolo(Generator.getProtocolNumber());
        uploadService.saveUploadData(uploadEntity);
    }

    private boolean isEnableToSend(PrestadorEntity prestador, EstabelecimentoEntity estabelecimento, NFSeEntity nfse, UploadEntity uploadEntity) throws Exception {
        // Verifica se a empresa licenciou o município
        EmpresaEntity company = empresaRepository.findById(estabelecimento.getEmpresaId()).orElseThrow(Exception::new);
        if (!company.getMunicipio().contains(nfse.getMunicipio())) {
            log.info("Empresa não tem o município cadastrado");
            uploadEntity.setSituacao(UploadStatus.WAITING);
            uploadService.saveUploadData(uploadEntity);
            return false;
        }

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
            empresaEstabelecimentoPrestador.setUploadBloqueado(false);

            empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);
        }

        if (empresaEstabelecimentoPrestador.isUploadBloqueado()) {
            log.info("Prestador tem bloqueio ativo na empresa");
            String[] time = estabelecimento.getHora().split(":");
            int hour = Integer.parseInt(time[0]);
            int minute = Integer.parseInt(time[1]);
            LocalDateTime limitDate = LocalDateTime.of(
                    LocalDateTime.now().getYear(),
                    LocalDateTime.now().getMonth(),
                    Integer.parseInt(estabelecimento.getDia()),
                    hour,
                    minute);
            if (nfse.getDhRecepcao().toLocalDate().toEpochDay() > limitDate.toLocalDate().toEpochDay() ||
                    nfse.getDhEmissao().toLocalDate().toEpochDay() < LocalDate.now().withDayOfMonth(1).toEpochDay()) {
                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setObservacao("Nota fiscal fora do prazo");
                uploadService.saveUploadData(uploadEntity);
                return false;
            }
        }
        return true;
    }
}
