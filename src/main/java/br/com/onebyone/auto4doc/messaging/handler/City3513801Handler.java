package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3513801Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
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
public class City3513801Handler implements CityHandler{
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

            //if (normalizedContent.contains(City3513801Dictionary.NOTA_FISCAL_SERVICOS)) {
            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 4));
                nfse.setCancelada("N");
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i - 2))) {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i - 2), dateFormat));
                    indexVisited.add(i - 2);
                    continue;
                }
                if (dateValidator.isValid(content.get(i - 3))) {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i - 3), dateFormat));
                    indexVisited.add(i - 3);
                    continue;
                }
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String stringDhEmissao = content.get(line);
                    if (dateValidator.isValid(stringDhEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDhEmissao, dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
                int index = i + 5;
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

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3513801Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3513801Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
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

            if ((TextSimilarityComparator.findSimilarity(City3513801Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3513801Dictionary.SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.INSS)) {
                indexVisited.add(i);
                if (normalizeString(content.get(i + 1)).equals(City3513801Dictionary.CSLL)) {
                    continue;
                }
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_TOTAL_DEDUCOES)) {
                indexVisited.add(i);
                try {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.ALIQUOTA_ISSQN)) {
                indexVisited.add(i);
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            //if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.IBS)) {
            //    nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
            //    indexVisited.add(i + 1);
            //    continue;
            //}

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_ISS)) {
                indexVisited.add(i);
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            //if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.CBS)) {
            //    nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
            //    indexVisited.add(i + 1);
            //    continue;
            //}

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.ISS_RETIDO)) {
                indexVisited.add(i);
                try {
                    if (convertValueToDouble(content.get(i + 1)) > 0) nfse.setIssRetido("S");
                } catch (Exception e) {
                    log.error(e.getMessage());
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (content.get(i + 1).equals("R$")) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                } else {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.DIADEMA.getCityCode(),
                        AvailableCities.DIADEMA.getName(),
                        AvailableCities.DIADEMA.getUf(),
                        null));
    }
}
