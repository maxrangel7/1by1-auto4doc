package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City5002704Dictionary;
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
public class City5002704Handler implements CityHandler {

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

            if (normalizedContent.contains(City5002704Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.NUMERO_NOTA)) {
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

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (document[0].startsWith(City5002704Dictionary.CPF_CNPJ)) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith(City5002704Dictionary.CPF_CNPJ)) {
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

            if ((TextSimilarityComparator.findSimilarity(City5002704Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City5002704Dictionary.TRIBUTAVEL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent));
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.IR)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }


            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.RPS)) {
                String[] rpsLine = normalizedContent.split("\\W+");
                nfse.setRpsNumero(rpsLine[2]);
                nfse.setRpsSerie(rpsLine[3]);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.SERVICO, normalizedContent.split(":")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.SERVICO)) {
                nfse.setServico(normalizedContent.split(" ")[1]);
                indexVisited.add(i);
                //continue;
            }

/*
            if (TextSimilarityComparator.findSimilarity(City5002704Dictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5002704Dictionary.OUTRAS_INFORMACOES)) {
                int localIndex = i + 1;
                while (localIndex < content.size()) {
                    indexVisited.add(localIndex);
                    String normalized = ConvertValues.normalizeString(content.get(localIndex));
                    if (normalized.contains(City5002704Dictionary.CANCELADA)) {
                        nfse.setCancelada("S");
                        break;
                    }
                    indexVisited.add(localIndex);
                    localIndex++;
                }
                indexVisited.add(i);
            }
*/
        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CAMPO_GRANDE.getCityCode(),
                        AvailableCities.CAMPO_GRANDE.getName(),
                        AvailableCities.CAMPO_GRANDE.getUf(),
                        null));
    }
}
