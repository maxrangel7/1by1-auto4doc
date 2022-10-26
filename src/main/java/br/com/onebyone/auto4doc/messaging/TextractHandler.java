package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.EmpEstabPrestId;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
import br.com.onebyone.auto4doc.service.NFSeService;
import br.com.onebyone.auto4doc.service.PrestadorService;
import br.com.onebyone.auto4doc.service.UploadService;
import br.com.onebyone.auto4doc.util.Generator;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class TextractHandler {
    private static final double THRESHOLD_COMPARISON = 0.80;
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;
    private final NFSeService nfSeService;
    private final UploadService uploadService;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService,
                           EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
    }

    public void handle(String processId, String content) {
        log.info("Recebendo mensagem da mensagem " + processId);
        Optional<UploadEntity> optionalUploadEntity = uploadService.findById(UUID.fromString(processId.replace("upload/", "")));
        if (optionalUploadEntity.isEmpty()) {
            log.error("Não há upload pendente para essa mensagem");
            return;
        }
        UploadEntity uploadEntity = optionalUploadEntity.get();
        PrestadorEntity prestador = new PrestadorEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NFSeEntity nfse = new NFSeEntity();
        nfse.setCaminhoPDF(processId + ".pdf");
        nfse.setStatus(UploadStatus.RECEIVED);
        nfse.setUpload(uploadEntity);
        nfse.setDhRecepcao(LocalDate.now());
        try {
            if (!handleInvoiceInformation(content, nfse, prestador, estabelecimento)) {
                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setObservacao("Não é um documento fiscal");
                uploadService.saveUploadData(uploadEntity);
                return;
            }
        } catch (TextractHandlerException e) {
            uploadEntity.setSituacao(UploadStatus.WAITING);
            //uploadEntity.setObservacao("Prefeitura não contratada");
            uploadService.saveUploadData(uploadEntity);
            return;
        }
        log.info(nfse.toString());
        log.info(prestador.toString());
        log.info(estabelecimento.toString());

        uploadEntity.setRazaoSocial(estabelecimento.getNome());
        uploadEntity.setNumeroNota(nfse.getNumeroNota().toString());
        uploadEntity.setSerieNota(nfse.getSerie());
        uploadEntity.setDataEmissao(nfse.getDhEmissao());
        uploadEntity.setSituacao(UploadStatus.RECEIVED);

        NFSeFilter filter = new NFSeFilter();
        filter.setEstabelecimento(estabelecimento.getId());
        filter.setPrestador(prestador.getId());
        filter.setNumeroNota(nfse.getNumeroNota());
        Optional<EstabelecimentoEntity> optionalEstabelecimento = estabelecimentoService.findById(estabelecimento.getId());
        if (optionalEstabelecimento.isEmpty()) {
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Estabelecimento não cadastrado");
            uploadService.saveUploadData(uploadEntity);
            return;
        }
        estabelecimento = optionalEstabelecimento.get();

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

        if (!isEnableToSend(prestador, estabelecimento, nfse, uploadEntity)) return;

        try {
            log.info("Copiar arquivo de upload para tomador");
            uploadService.copyNFSeToTomador(nfse);
            nfse.setStatus(uploadEntity.getSituacao());
            nfse.setCaminhoPDF(nfse.getCaminhoPDF().replace("upload/", ""));
            nfSeService.saveNFSe(nfse);
        } catch (Exception e) {
            uploadEntity.setSituacao(UploadStatus.REJECTED);
            uploadEntity.setObservacao("Falha ao incluir NFSe, tentar novamente");
        }

        log.info("Atualizando status de upload: " + uploadEntity);
        uploadEntity.setProtocolo(Generator.getProtocolNumber());
        uploadService.saveUploadData(uploadEntity);
    }

    private boolean isEnableToSend(PrestadorEntity prestador, EstabelecimentoEntity estabelecimento, NFSeEntity nfse, UploadEntity uploadEntity) {
        EmpEstabPrestId empEstabPrestId = new EmpEstabPrestId(estabelecimento.getEmpresaId(), estabelecimento.getId(), prestador.getId());
        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                empresaEstabelecimentoPrestadorRepository.findById(empEstabPrestId)
                        .orElse(new EmpresaEstabelecimentoPrestadorEntity(empEstabPrestId, false));
        empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);

        if (empresaEstabelecimentoPrestador.isUploadBloqueado()) {
            String[] time = estabelecimento.getHora().split(":");
            int hour = Integer.parseInt(time[0]);
            int minute = Integer.parseInt(time[1]);
            LocalDateTime limitDate = LocalDateTime.of(
                    LocalDateTime.now().getYear(),
                    LocalDateTime.now().getMonth(),
                    Integer.parseInt(estabelecimento.getDia()),
                    hour,
                    minute);
            if (nfse.getDhRecepcao().toEpochDay() > limitDate.toLocalDate().toEpochDay() ||
                    nfse.getDhEmissao().toEpochDay() <
                            LocalDate.of(LocalDate.now().getYear(), LocalDate.now().getMonth(), 1).toEpochDay()) {
                uploadEntity.setSituacao(UploadStatus.REJECTED);
                uploadEntity.setObservacao("Nota fiscal fora do prazo");
                uploadService.saveUploadData(uploadEntity);
                return false;
            }
        }
        return true;
    }

    private Boolean handleInvoiceInformation(String content,
                                             NFSeEntity nfse,
                                             PrestadorEntity prestador,
                                             EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        List<String> contentLines = Arrays.stream(content.split("\n")).collect(Collectors.toList());
        boolean isInvoice = false;

        for (int i = 0; i < contentLines.size(); i++) {
            if (!indexVisited.add(i)) {
                continue;
            }
            String normalizedContent = normalizeString(contentLines.get(i));

            if (normalizedContent.contains("nota fiscal eletronica de servicos") || normalizedContent.contains("nota fiscal de servicos eletronica")) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith("prefeitura municipal de") || (normalizedContent.startsWith("prefeitura do municipio de") || normalizedContent.startsWith("prefeitura da cidade do"))) {
                String splitter = normalizedContent.contains(" de ") ? " de " : " do ";
                String[] stringParts = normalizedContent.split(splitter);
                String city = stringParts[stringParts.length - 1];
                //TODO criar um registro de cidades atendidas
                if (!city.equals("sao paulo") && !city.equals("campinas")) {
                    throw new TextractHandlerException("Cidade ainda não disponível para leitura de lotas");
                }
            }

            if (TextSimilarityComparator.findSimilarity("numero nota", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("numero nota")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    if (contentLines.get(index).matches("\\d+")) {
                        nfse.setNumeroNota(Long.valueOf(contentLines.get(index)));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("data hora emissao", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("data hora emissao")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(contentLines.get(index), dateFormat));
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        System.out.println(e.getMessage());
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo verificacao", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("codigo verificacao")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    if (contentLines.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(contentLines.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("rps", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("rps")) {
                String[] rpsLine = contentLines.get(i).split("\\W+");
                for (String item : rpsLine) {
                    if (item.matches("\\d+")) {
                        if (nfse.getRpsNumero() == 0) {
                            nfse.setRpsNumero(Integer.parseInt(item));
                        } else {
                            nfse.setRpsSerie(item);
                            break;
                        }
                    }
                }
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("prestador servicos", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("prestador servicos")) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines.get(line).split(": ");
                    if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity("nome/razao social", normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("tomador servicos", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("tomador servicos")) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity("nome/razao social", normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("discriminacao servicos", normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add("discriminacao servicos")) {
                StringBuilder builder = new StringBuilder();
                int count = 0;
                while (TextSimilarityComparator.findSimilarity("valor total servico", normalizeString(contentLines.get(i + count)).split(" = ")[0]) < THRESHOLD_COMPARISON &&
                        TextSimilarityComparator.findSimilarity("tributavel", normalizeString(contentLines.get(i + count))) < THRESHOLD_COMPARISON) {
                    if (count == 0) count = 1;
                    builder.append(contentLines.get(i + count));
                    String normalizedLine = normalizeString(contentLines.get(i + count));
                    if (TextSimilarityComparator.findSimilarity("iss", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor iss")) {
                        String[] issLine = normalizedLine.split(" ");
                        nfse.setValorPis(convertValueToDouble(issLine[issLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity("pis", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("pis")) {
                        String[] pisLine = normalizedLine.split(" ");
                        nfse.setValorPis(convertValueToDouble(pisLine[pisLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity("cofins", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("cofins")) {
                        String[] cofinsLine = normalizedLine.split(" ");
                        nfse.setValorCofins(convertValueToDouble(cofinsLine[cofinsLine.length - 1]));
                    }

                    indexVisited.add(i);
                    count++;
                }
                int size = Math.min(builder.length(), 255);
                nfse.setDescricao(builder.substring(0, size));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total servico", normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor total servico")) {
                nfse.setValorServico(Double.parseDouble(normalizedContent.split("r\\$ ")[1].replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total nota", normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor total nota")) {
                nfse.setValorServico(Double.parseDouble(normalizedContent.split("r\\$ ")[1].replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo servico", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("codigo servico")) {
                nfse.setServico(contentLines.get(i + 1).split(" ")[0]);
                indexVisited.add(i);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("servico:", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("codigo servico")) {
                nfse.setServico(normalizedContent.split(" ")[1]);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total deducoes (r$)", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("valor total deducoes")) {
                nfse.setValorDeducao(Double.parseDouble(contentLines.get(i + 5).replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100);
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("base calculo (r$)", normalizedContent) > THRESHOLD_COMPARISON) {
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("aliquota (%)", normalizedContent) > THRESHOLD_COMPARISON ||
                    TextSimilarityComparator.findSimilarity("aliquota issqn:", normalizedContent) > THRESHOLD_COMPARISON) && labelVisited.add("aliquota iss")) {
                nfse.setAliqIss(Double.parseDouble(contentLines.get(i + 5).replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100);
                indexVisited.add(i + 5);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("valor iss (r$)", normalizedContent) > THRESHOLD_COMPARISON ||
                    TextSimilarityComparator.findSimilarity("issqn devido:", normalizedContent) > THRESHOLD_COMPARISON) && labelVisited.add("valor iss")) {
                nfse.setValorIss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("pis", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("pis")) {
                nfse.setValorPis(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("cofins", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("cofins")) {
                nfse.setValorCofins(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("inss", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("inss")) {
                nfse.setValorInss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("ir", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("irpf")) {
                nfse.setValorInss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("csll", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("csll")) {
                nfse.setValorCsll(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("outras informacoes", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("outras informacoes")) {
                int localIndex = i + 1;
                while (localIndex < contentLines.size()) {
                    indexVisited.add(localIndex);
                    String normalized = normalizeString(contentLines.get(localIndex));
                    if (normalized.contains("foi cancelada em")) {
                        nfse.setCancelada("S");
                        break;
                    }
                    indexVisited.add(localIndex);
                    localIndex++;
                }
                indexVisited.add(i);
            }
        }
        return isInvoice;
    }

    private double convertValueToDouble(String input) {
        if (input.startsWith("R$")) {
            input = input.replace("R$ ", "");
        }
        try {
            return Double.parseDouble(input.replace(",", "."));
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return 0.00;
        }
    }

    private String normalizeString(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase().replaceAll("[^\\p{ASCII}]", "");
    }
}
