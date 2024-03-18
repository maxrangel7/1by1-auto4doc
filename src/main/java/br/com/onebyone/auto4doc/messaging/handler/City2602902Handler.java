package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2602902Dictionary;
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
public class City2602902Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.NUMERO_NOTA)) {
                int iterator = i + 1;
                while(!content.get(iterator).matches("\\d+")) {
                    iterator++;
                }
                nfse.setNumeroNota(content.get(iterator));
                indexVisited.add(iterator);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String date = content.get(i+2).replace(" às ", " ");
                    nfse.setDhEmissao(LocalDateTime.parse(date, dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 14;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    content.set(line, content.get(line).replace(":", ""));
                    if (City2602902Dictionary.CNPJ.contains(normalizeString(content.get(line)))) {
                        String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (normalizeString(content.get(line)).contains(City2602902Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).substring(13));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 13;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    content.set(line, content.get(line).replace(":", ""));
                    if (normalizeString(content.get(line)).contains(City2602902Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 1));
                    } else if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.CPF_CNPJ_PAS, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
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

            if ((TextSimilarityComparator.findSimilarity(City2602902Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City2602902Dictionary.VALOR_TOTAL_NOTA))) {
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

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" r\\$:")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i).split(" R\\$:")[1]));
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.IRPJ, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.IRPJ)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.ALIQUOTA, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.ALIQUOTA)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.VALOR_ISS, normalizedContent.replace(" (r$)", "")) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.RPS)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.SERVICO)) {
                String[] strings = content.get(i + 1).split("-");
                nfse.setServico(strings[0]);
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City2602902Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2602902Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido("S");
            }
        }

        if (isInvoice) {
            nfse.setValorNota(
                    nfse.getValorServico()
                            - nfse.getValorCofins()
                            - nfse.getValorCsll()
                            - nfse.getValorInss()
                            - nfse.getValorIrrf()
                            - nfse.getValorPis()
                            - nfse.getValorDeducao()
            );
            if (nfse.getIssRetido() != null && nfse.getIssRetido().equals("S")) nfse.setValorNota(nfse.getValorNota() - nfse.getValorIss());
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CABO_SANTO_AGOSTINHO.getCityCode(),
                        AvailableCities.CABO_SANTO_AGOSTINHO.getName(),
                        AvailableCities.CABO_SANTO_AGOSTINHO.getUf(),
                        null));
    }
}
