package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City2211001Dictionary;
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
public class City2211001Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        prestador.setNome(content.get(0));

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 7;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).contains("RPS")) {
                    if (content.get(i + 7).contains("/")) {
                        nfse.setNumeroNota(content.get(i + 7).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 7).split("/")[1].trim());
                    } else {
                        nfse.setNumeroNota(content.get(i + 7).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 7).split(" ")[1].trim());
                    }
                    nfse.setCancelada("N");
                    indexVisited.add(i + 7);
                } else {
                    if (content.get(i + 3).contains("/")) {
                        nfse.setNumeroNota(content.get(i + 3).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 3).split("/")[1].trim());
                    } else if (content.get(i + 4).contains("/")) {
                        nfse.setNumeroNota(content.get(i + 4).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 4).split("/")[1].trim());
                    } else if (content.get(i + 5).contains("/")) {
                        nfse.setNumeroNota(content.get(i + 5).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 5).split("/")[1].trim());
                    } else if (content.get(i + 5).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")){
                        nfse.setNumeroNota(content.get(i + 5).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 5).split(" ")[1].trim());
                    } else if (content.get(i + 4).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                        nfse.setNumeroNota(content.get(i + 4).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 4).split(" ")[1].trim());
                    } else if (content.get(i + 3).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                        nfse.setNumeroNota(content.get(i + 3).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 3).split(" ")[1].trim());
                    }
                    nfse.setCancelada("N");
                }
                continue;
            }

            if (normalizedContent.startsWith(City2211001Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City2211001Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2211001Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2211001Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 2));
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

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2211001Dictionary.TOMADOR_SERVICOS_LIMITE, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2211001Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 2));
                    }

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

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.CODIGO_SERVICO_LC116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.CODIGO_SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).contains(City2211001Dictionary.OBSERVACAO))) {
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

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.ISS_RETIDO)) {
                if (content.get(i + 3).contains("NÃO")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.ALIQUOTA_ISS)) {
                if (content.get(i + 6).contains("*")) continue;
                if (content.get(i + 6).equals("RETENÇÕES")) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2211001Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2211001Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.TERESINA.getCityCode(),
                        AvailableCities.TERESINA.getName(),
                        AvailableCities.TERESINA.getUf(),
                        null));
    }
}
