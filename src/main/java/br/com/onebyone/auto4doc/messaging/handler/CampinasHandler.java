package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.CampinasDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class CampinasHandler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(CampinasDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.NUMERO_NOTA)) {
                int index = i + 1;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        //nfse.setNumeroNota(Long.valueOf(content.get(index)));
                        nfse.setNumeroNota(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.DATA_HORA_EMISSAO)) {
                int index = i + 1;
                while (index < content.size()) {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(index), dateFormat));
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.RPS)) {
                String[] rpsLine = normalizedContent.split("\\W+");
                for (String item : rpsLine) {
                    if (item.matches("\\d+")) {
                        if (nfse.getRpsNumero().isEmpty()) {
                            nfse.setRpsNumero(item);
                        } else {
                            nfse.setRpsSerie(item);
                            break;
                        }
                    }
                }
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (document[0].startsWith(CampinasDictionary.CPF_CNPJ)) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(CampinasDictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(CampinasDictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith(CampinasDictionary.CPF_CNPJ)) {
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

            if ((TextSimilarityComparator.findSimilarity(CampinasDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder builder = new StringBuilder();
                int count = 0;
                while (TextSimilarityComparator.findSimilarity(CampinasDictionary.TRIBUTAVEL, normalizeString(content.get(i + count))) < THRESHOLD_COMPARISON) {
                    if (count == 0) count = 1;
                    builder.append(content.get(i + count));

                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(i + count));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    if (TextSimilarityComparator.findSimilarity(CampinasDictionary.ISS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.ISS)) {
                        String[] issLine = normalizedContent.split(" ");
                        nfse.setValorPis(convertValueToDouble(issLine[issLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity(CampinasDictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.PIS)) {
                        String[] pisLine = normalizedContent.split(" ");
                        nfse.setValorPis(convertValueToDouble(pisLine[pisLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity(CampinasDictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.COFINS)) {
                        String[] cofinsLine = normalizedContent.split(" ");
                        nfse.setValorCofins(convertValueToDouble(cofinsLine[cofinsLine.length - 1]));
                    }

                    indexVisited.add(i);
                    count++;
                }
                int size = Math.min(builder.length(), 255);
                nfse.setDescricao(builder.substring(0, size));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent));
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.SERVICO, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.SERVICO)) {
                nfse.setServico(normalizedContent.split(" ")[1]);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.IR)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(CampinasDictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CampinasDictionary.OUTRAS_INFORMACOES)) {
                int localIndex = i + 1;
                while (localIndex < content.size()) {
                    indexVisited.add(localIndex);
                    String normalized = ConvertValues.normalizeString(content.get(localIndex));
                    if (normalized.contains(CampinasDictionary.CANCELADA)) {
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

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CAMPINAS.getCityCode(),
                        AvailableCities.CAMPINAS.getName(),
                        AvailableCities.CAMPINAS.getUf(),
                        null));
    }
}
