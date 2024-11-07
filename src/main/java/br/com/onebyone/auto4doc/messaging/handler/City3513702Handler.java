package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3513702Dictionary;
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
public class City3513702Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(City3513702Dictionary.NUMERO_NOTA) && labelVisited.add(City3513702Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i).split(" ");
                nfse.setNumeroNota(strings[2]);
                nfse.setSerie(strings[1].substring(0,3));
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                String normalizedString = normalizeString(content.get(line));
                while (!(normalizedString.contains(City3513702Dictionary.TOMADOR_SERVICOS))) {
                    if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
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

                    if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.SERVICO, normalizedString) > THRESHOLD_COMPARISON) {
                        String string = content.get(line + 1).replaceAll("[^0-9]", "");
                        String codigoServico = getCodigoServico(string);
                        if (codigoServico != null){
                            nfse.setServico(codigoServico);
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.SERVICO_LC_116, normalizedString) > THRESHOLD_COMPARISON) {
                        String codigoServico = getCodigoServico(content.get(line + 1));
                        if (codigoServico != null){
                            nfse.setServicoLC116(codigoServico);
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId()) && StringUtils.hasLength(nfse.getServico()) && StringUtils.hasLength(nfse.getServicoLC116())) {
                        break;
                    }
                    line++;
                    normalizedString = normalizeString(content.get(line));
                }
                continue;
            }

            if (normalizedContent.contains(City3513702Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                String normalizedString = normalizeString(content.get(line));
                while (!(normalizedString.contains(City3513702Dictionary.DISCRIMINACAO_SERVICOS))) {
                    if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    } else if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.CNPJ_CPF, normalizedString) > THRESHOLD_COMPARISON) {
                        String text = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(text);
                        nfse.setEstabelecimento(text);
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                    normalizedString = normalizeString(content.get(line));
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3513702Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.DISCRIMINACAO_SERVICOS)) {
                nfse.setDescricao(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1),5));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513702Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513702Dictionary.ISS_RETIDO)) {
                try {
                    if (convertValueToDouble(content.get(i + 9)) > 0) {
                        nfse.setIssRetido("S");
                    } else {
                        nfse.setIssRetido("N");
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 9);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.DESCALVADO.getCityCode(),
                        AvailableCities.DESCALVADO.getName(),
                        AvailableCities.DESCALVADO.getUf(),
                        null));
    }

}
