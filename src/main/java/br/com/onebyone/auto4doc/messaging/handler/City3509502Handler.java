package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3509502Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3509601Dictionary;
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
public class City3509502Handler implements CityHandler {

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

            if (normalizedContent.startsWith(City3509502Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).contains("RPS")) {
                    if (content.get(i + 5).contains("/")) {
                        nfse.setNumeroNota(content.get(i + 5).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 5).split("/")[1].trim());
                    } else {
                        nfse.setNumeroNota(content.get(i + 5).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 5).split(" ")[1].trim());
                    }
                    nfse.setCancelada("N");
                    indexVisited.add(i + 5);
                } else {
                    if (content.get(i + 6).contains("/") && content.get(i + 6).split("/")[1].matches(".*[A-Za-z].")) {
                        nfse.setNumeroNota(content.get(i + 6).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 6).split("/")[1].trim());
                    } else if (content.get(i + 5).contains("/") && content.get(i + 5).split("/")[1].matches(".*[A-Za-z].")) {
                        nfse.setNumeroNota(content.get(i + 5).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 5).split("/")[1].trim());
                    } else if (content.get(i + 4).contains("/") && content.get(i + 4).split("/")[1].matches(".*[A-Za-z].")) {
                        nfse.setNumeroNota(content.get(i + 4).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 4).split("/")[1].trim());
                    } else if (content.get(i + 3).contains("/") && content.get(i + 3).split("/")[1].matches(".*[A-Za-z].")) {
                        if (!content.get(i + 3).split("/")[1].matches("[A-Za-z]")) continue;
                        nfse.setNumeroNota(content.get(i + 3).split("/")[0].trim());
                        nfse.setSerie(content.get(i + 3).split("/")[1].trim());
                    } else if (content.get(i + 6).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")){
                        if (!content.get(i + 6).split(" ")[1].matches("[A-Za-z]")) continue;
                        nfse.setNumeroNota(content.get(i + 6).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 6).split(" ")[1].trim());
                    } else if (content.get(i + 5).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")){
                        if (!content.get(i + 5).split(" ")[1].matches("[A-Za-z]")) continue;
                        nfse.setNumeroNota(content.get(i + 5).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 5).split(" ")[1].trim());
                    } else if (content.get(i + 4).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")){
                        if (!content.get(i + 4).split(" ")[1].matches("[A-Za-z]")) continue;
                        nfse.setNumeroNota(content.get(i + 4).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 4).split(" ")[1].trim());
                    } else if (content.get(i + 3).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")){
                        if (!content.get(i + 3).split(" ")[1].matches("[A-Za-z]")) continue;
                        nfse.setNumeroNota(content.get(i + 3).split(" ")[0].trim());
                        nfse.setSerie(content.get(i + 3).split(" ")[1].trim());
                    }
                    nfse.setCancelada("N");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.NUMERO_RPS)) {
                if (content.get(i + 5).contains("/")) {
                    nfse.setRpsNumero(content.get(i + 5).split("/")[0].trim());
                    nfse.setRpsSerie(content.get(i + 5).split("/")[1].trim());
                } else {
                    nfse.setRpsNumero(content.get(i + 5).split(" ")[0].trim());
                    nfse.setRpsSerie(content.get(i + 5).split(" ")[1].trim());
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City3509502Dictionary.CODIGO_VERIFICACAO)) {
                if (content.get(i + 1).startsWith("Chave de Acesso")) {
                    nfse.setCodigoVerificacao(content.get(i + 2));
                    indexVisited.add(i + 2);
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 1));
                    indexVisited.add(i + 1);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3509502Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 2));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3509502Dictionary.TOMADOR_LIMITE, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if ((normalizedContent.startsWith(City3509502Dictionary.DISCRIMINACAO_SERVICOS)) && labelVisited.add(City3509502Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 2;
                while (!(normalizeString(content.get(line)).startsWith(City3509502Dictionary.TRIBUTACAO))) {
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

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.ISS_RETIDO)) {
                if (content.get(i + 3).equals("NÃO RETIDO")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.ALIQUOTA_ISSQN)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 6));
                    indexVisited.add(i + 6);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.VALOR_ISS)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509502Dictionary.VALOR_ISS_2, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509502Dictionary.VALOR_ISS_2)) {
                if (convertValueToDouble(content.get(i + 7)) > 0) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 7);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509502Dictionary.VALOR_LIQUIDO_NOTA)) {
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
                        AvailableCities.CAMPINAS.getCityCode(),
                        AvailableCities.CAMPINAS.getName(),
                        AvailableCities.CAMPINAS.getUf(),
                        null));
    }
}
