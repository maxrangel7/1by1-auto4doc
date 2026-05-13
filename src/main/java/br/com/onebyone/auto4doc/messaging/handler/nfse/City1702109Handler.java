package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City1702109Dictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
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
public class City1702109Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean hasIBS = content.stream()
                .map(ConvertValues::normalizeString)
                .anyMatch(line ->
                        TextSimilarityComparator.findSimilarity(
                                City1702109Dictionary.VALOR_CBS, line
                        ) > THRESHOLD_COMPARISON
                );

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                nfse.setCodigoVerificacao(content.get(i - 1));
                indexVisited.add(i - 1);
                continue;
            }

            if (normalizedContent.startsWith((City1702109Dictionary.NUMERO_NOTA)) && labelVisited.add(City1702109Dictionary.NUMERO_NOTA)) {
                String numeroNota = normalizedContent.split(": ")[1] + content.get(i + 4);
                nfse.setNumeroNota(numeroNota);
                nfse.setCancelada("N");
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.DATA_HORA_EMISSAO)) {
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City1702109Dictionary.PRESTADOR_SERVICOS))) {
                    if (content.get(line).matches("([0-9]{2}[\\\\/][0-9]{2}[\\\\/][0-9]{4}[\\\\ ][0-9]{2}[\\\\:][0-9]{2}[\\\\:][0-9]{2})")) {
                        try {
                            nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                    }
                    indexVisited.add(line);
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1702109Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.RAZAO_SOCIAL_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).contains(City1702109Dictionary.TOMADOR_SERVICOS_LIMITE))) {
                    if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    }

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

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City1702109Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_SERVICO_NOTA)) {
                if (hasIBS) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 8)));
                    indexVisited.add(i + 8);
                } else {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (hasIBS) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 8)));
                    indexVisited.add(i + 8);
                } else {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.ALIQUOTA_ISS)) {
                if (hasIBS) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 8), 2));
                    indexVisited.add(i + 8);
                } else {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5), 2));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_ISS)) {
                if (hasIBS) {
                    if (content.get(i + 8).contains("*")) continue;
                    nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                    indexVisited.add(i + 8);
                } else {
                    if (content.get(i + 5).contains("*")) continue;
                    nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.ISS_RETIDO)) {
                if (hasIBS) {
                    if (content.get(i + 8).contains("*")) {
                        nfse.setIssRetido("N");
                        indexVisited.add(i + 8);
                        continue;
                    }

                    if (convertValueToDouble(content.get(i + 8)) > 0) {
                        nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                        nfse.setIssRetido("S");
                    } else {
                        nfse.setIssRetido("N");
                    }
                    indexVisited.add(i + 8);
                } else {
                    if (content.get(i + 5).contains("*")) {
                        nfse.setIssRetido("N");
                        indexVisited.add(i + 5);
                        continue;
                    }

                    if (convertValueToDouble(content.get(i + 5)) > 0) {
                        nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                        nfse.setIssRetido("S");
                    } else {
                        nfse.setIssRetido("N");
                    }
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (hasIBS) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 7);
                } else {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ARAGUAINA.getCityCode(),
                        AvailableCities.ARAGUAINA.getName(),
                        AvailableCities.ARAGUAINA.getUf(),
                        null));
    }
}
