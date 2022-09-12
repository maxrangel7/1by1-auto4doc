package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
import br.com.onebyone.auto4doc.service.NFSeService;
import br.com.onebyone.auto4doc.service.PrestadorService;
import br.com.onebyone.auto4doc.service.UploadService;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
public class TextractHandler {
    private static final double THRESHOLD_COMPARISON = 0.80;
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;
    private final NFSeService nfSeService;
    private final UploadService uploadService;

    public TextractHandler(PrestadorService prestadorService,
                           EstabelecimentoService estabelecimentoService,
                           NFSeService nfSeService,
                           UploadService uploadService) {
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
        this.nfSeService = nfSeService;
        this.uploadService = uploadService;
    }

    public void handle(String processId, String content) {
        PrestadorEntity prestador = new PrestadorEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        NFSeEntity nfse = new NFSeEntity();
        nfse.setArquivoPDF(processId + ".pdf");
        nfse.setStatus("1");

        associateValues(content, nfse, prestador, estabelecimento);

        UploadEntity uploadEntity = uploadService.findById(processId).orElse(new UploadEntity());
        uploadEntity.setRazaoSocial(estabelecimento.getNome());
        uploadEntity.setNumeroNota(nfse.getNumeroNota().toString());
        uploadEntity.setSerieNota(nfse.getSerie());
        uploadEntity.setDataEmissao(nfse.getDhEmissao().toString());
        uploadEntity.setSituacao(UploadStatus.RECEIVED);
        uploadService.saveUploadData(uploadEntity);
        log.info(nfse.toString());
        log.info(prestador.toString());
        log.info(estabelecimento.toString());
        prestadorService.save(prestador);
        estabelecimentoService.save(estabelecimento);
        nfSeService.saveNFSe(nfse);
    }

    private void associateValues(String content,
                                 NFSeEntity nfse,
                                 PrestadorEntity prestador,
                                 EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String[] contentLines = content.split(System.lineSeparator());
        Set<Integer> visited = new HashSet<>();
        for (int i = 0; i < contentLines.length; i++) {
            if (!visited.add(i)) {
                continue;
            }
            String normalizedContent = Normalizer.normalize(contentLines[i], Normalizer.Form.NFD).toLowerCase();

            if (TextSimilarityComparator.findSimilarity("número nota", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setNumeroNota(Long.valueOf(contentLines[i + 1]));
                visited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("data hora emissao", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setDhEmissao(LocalDate.parse(contentLines[i + 1], dateFormat));
                visited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo verificacao", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setCodigoVerificacao(contentLines[i + 3]);
                visited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("rps", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON) {
                String[] rps = contentLines[i].split(" ");
                nfse.setRpsNumero(Integer.parseInt(rps[2]));
                nfse.setRpsSerie(rps[4].replace(",", ""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("prestador servicos", normalizedContent) > THRESHOLD_COMPARISON) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines[line].split(": ");
                    if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setCpfCnpj(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity("nome/razao social", Normalizer.normalize(document[0], Normalizer.Form.NFD).toLowerCase()) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    visited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getCpfCnpj())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("tomador servicos", normalizedContent) > THRESHOLD_COMPARISON) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines[line].split(": ");
                    if (TextSimilarityComparator.findSimilarity("nome/razao social", Normalizer.normalize(document[0], Normalizer.Form.NFD).toLowerCase()) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        estabelecimento.setCpfCnpj(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    }
                    visited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getCpfCnpj())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("discriminacao servicos", normalizedContent)) > THRESHOLD_COMPARISON) {
                StringBuilder builder = new StringBuilder();
                int count = 0;
                while (TextSimilarityComparator.findSimilarity("valor total servico", Normalizer.normalize(contentLines[i + count], Normalizer.Form.NFD).toLowerCase().split(" = ")[0]) < THRESHOLD_COMPARISON) {
                    if (count == 0) count = 1;
                    builder.append(contentLines[i + count]);
                    count++;
                }
                if(builder.length() > 255) {
                    nfse.setDescricao(builder.substring(0, 255));
                } else {
                    nfse.setDescricao(builder.toString());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total servico", normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON) {
                nfse.setValorServico(Double.parseDouble(normalizedContent.split("r\\$ ")[1].replace(",", ".")));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo servico", normalizedContent) > THRESHOLD_COMPARISON ||
                    TextSimilarityComparator.findSimilarity("servico prestado", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setServico(contentLines[i + 1].split(" ")[0]);
                visited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total deducoes (r$)", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setValorDeducao(Double.parseDouble(contentLines[i + 5].replace(",", ".")));
                visited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("base calculo (r$)", normalizedContent) > THRESHOLD_COMPARISON) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("aliquota (%)", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setAliqIss(Double.parseDouble(contentLines[i + 5].replace(",", ".").replace("%", "")));
                visited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor iss (r$)", normalizedContent) > THRESHOLD_COMPARISON) {
                nfse.setValorIss(Double.parseDouble(contentLines[i + 5].replace(",", ".")));
                visited.add(i + 5);
            }
        }
    }
}
