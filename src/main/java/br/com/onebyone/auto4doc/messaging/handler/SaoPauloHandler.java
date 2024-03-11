package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.SaoPauloDictionary;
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
public class SaoPauloHandler implements CityHandler {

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

            if (normalizedContent.contains(SaoPauloDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));

                    indexVisited.add(i + 1);
                    continue;
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CODIGO_VERIFICACAO)) {
                if (normalizeString(content.get(i + 1)).startsWith(SaoPauloDictionary.RPS)) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    indexVisited.add(i + 3);
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 2));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.RPS)) {
                String[] rpsLine = normalizedContent.split("\\W+");
                nfse.setRpsNumero(rpsLine[2]);
                // Set serie
                boolean hasSerie = false;
                for (String item : rpsLine) {
                    if (hasSerie) {
                        nfse.setRpsSerie(item.toUpperCase());
                        break;
                    }
                    if (item.equals("serie")) hasSerie = true;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 6;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (document[0].startsWith(SaoPauloDictionary.CPF_CNPJ)) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith(SaoPauloDictionary.CPF_CNPJ)) {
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

            if ((TextSimilarityComparator.findSimilarity(SaoPauloDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_TOTAL_SERVICO, normalizeString(content.get(line)).split(" = ")[0]) > THRESHOLD_COMPARISON)) {
                    // Get ordem compra
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.contains(SaoPauloDictionary.ORDEM_COMPRA)) {
                        int startIndexCompra = normalizeString.indexOf(SaoPauloDictionary.ORDEM_COMPRA) + SaoPauloDictionary.ORDEM_COMPRA.length();
                        int endIndexCompra = normalizeString.indexOf(SaoPauloDictionary.ORDEM_COMPRA_LINHA) - 1;
                        String ordemCompra = endIndexCompra < 0 ? content.get(line).substring(startIndexCompra) : content.get(line).substring(startIndexCompra, endIndexCompra);

                        nfse.setOrdemServico(ordemCompra.replaceAll("[^a-zA-Z0-9]", ""));

                        if (normalizeString.contains(SaoPauloDictionary.ORDEM_COMPRA_LINHA)) {
                            String linha = getLinha(normalizeString);
                            nfse.setOrdemServicoLinha(linha);
                        }
                    }
                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_TOTAL_SERVICO, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.VALOR_TOTAL_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CODIGO_SERVICO)) {
                log.info("Codigo Servico: " + content.get(i + 1));
                nfse.setServico(content.get(i + 1).split(" ")[0]);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.INSS)) {
                if (content.get(i + 4).contains("PIS")) {
                    nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                    //indexVisited.add(i + 5);
                }
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                //indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.OUTRAS_INFORMACOES)) {
                int localIndex = i + 1;
                while (localIndex < content.size()) {
                    indexVisited.add(localIndex);
                    String normalized = ConvertValues.normalizeString(content.get(localIndex));
                    if (normalized.contains(SaoPauloDictionary.CANCELADA)) {
                        nfse.setCancelada("S");
                        break;
                    } else nfse.setCancelada("N");
                    indexVisited.add(localIndex);
                    localIndex++;
                }
                indexVisited.add(i);
            }
        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico()-nfse.getValorDeducao());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(AvailableCities.SAO_PAULO.getCityCode(),
                        AvailableCities.SAO_PAULO.getName(),
                        AvailableCities.SAO_PAULO.getUf(),
                        null));
    }

    private static String getLinha(String text) {
        int startIndexLinha = text.indexOf(SaoPauloDictionary.ORDEM_COMPRA_LINHA) + SaoPauloDictionary.ORDEM_COMPRA_LINHA.length();
        String resultLinha1 = text.substring(startIndexLinha);
        String resultLinha2 = resultLinha1.replaceAll("[^a-zA-Z0-9 ]", "");
        String resultLinha3 = resultLinha2.replaceAll("^\\s*", "");

        int endIndex = resultLinha3.indexOf(" ");
        return endIndex < 0 ? resultLinha3 : resultLinha3.substring(0,resultLinha3.indexOf(" "));
    }

}
