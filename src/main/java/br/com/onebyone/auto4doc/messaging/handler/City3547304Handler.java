package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3538006Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3547304Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3547304Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.SERIE_NOTA) && labelVisited.add(City3547304Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i).split(": ")[1]);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City3547304Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String[] dataEmissao = normalizedContent.split(":");
                    if (dataEmissao.length > 1) {
                        nfse.setDhEmissao(LocalDate.parse(dataEmissao[1].trim(), dateFormat).atStartOfDay());
                    } else {
                        nfse.setDhEmissao(LocalDate.parse(content.get(i + 1), dateFormat).atStartOfDay());
                        indexVisited.add(i + 1);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City3547304Dictionary.CODIGO_VERIFICACAO)) {
                String[] codigoVerificacao = normalizedContent.split(":");
                if (codigoVerificacao.length > 1) {
                    nfse.setCodigoVerificacao(codigoVerificacao[1].trim());
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3547304Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City3547304Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(": ")[1]);
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3547304Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City3547304Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(": ")[1]);
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3547304Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3547304Dictionary.TRIBUTAVEL, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null) {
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

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_TOTAL_NOTA)) {
                double valorServico = convertValueToDouble(content.get(i + 1).split(" ")[1]);
                if (valorServico > 0) {
                    nfse.setValorServico(valorServico);
                    indexVisited.add(i + 1);
                } else {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 2).split(" ")[1]));
                    indexVisited.add(i + 2);
                }

                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1).split(" ")[1]));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.PIS) && labelVisited.add(City3547304Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.COFINS) && labelVisited.add(City3547304Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.INSS) && labelVisited.add(City3547304Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.IR) && labelVisited.add(City3547304Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.CSLL) && labelVisited.add(City3547304Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6).replace("%", ""), 4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

//            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_IBS)) {
//                double ibs = convertValueToDouble(content.get(i + 5));
//                if (ibs > 0) {
//                    nfse.setValorIbs(ibs);
//                    indexVisited.add(i + 5);
//                } else {
//                    nfse.setValorIbs(convertValueToDouble(content.get(i + 6)));
//                    indexVisited.add(i + 6);
//                }
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.VALOR_CBS)) {
//                nfse.setValorCbs(convertValueToDouble(content.get(i + 5)));
//                indexVisited.add(i + 5);
//                continue;
//            }

            if (TextSimilarityComparator.findSimilarity(City3547304Dictionary.ENQUADRAMENTO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304Dictionary.ENQUADRAMENTO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null) {
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3547304Dictionary.RECOLHIMENTO) && labelVisited.add(City3547304Dictionary.RECOLHIMENTO)) {
                String[] strings = content.get(i).split(":");
                if (strings[1].strip().equalsIgnoreCase("sem retenção")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SANTANA_DE_PARNAIBA.getCityCode(),
                        AvailableCities.SANTANA_DE_PARNAIBA.getName(),
                        AvailableCities.SANTANA_DE_PARNAIBA.getUf(),
                        null));
    }

}
