package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.DANFSeDictionary;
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
public class DANFSeHandler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DANFSeDictionary.NOTA_FISCAL_SERVICO)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.NUMERO_NOTA)) {
                int index = i + 3;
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DATA_HORA_EMISSAO)) {
                int index = i + 3;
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DPS)) {
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        nfse.setRpsNumero(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DPS_SERIE, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DPS_SERIE)) {
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        nfse.setRpsSerie(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.PRESTADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.PRESTADOR_SERVICO)) {
                int numberOfLines = i + 20;
                String municipioNome = null;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > THRESHOLD_COMPARISON) {
                        String idPrestador = content.get(line + 4).replaceAll("[^0-9]", "");
                        prestador.setId(idPrestador);
                        nfse.setPrestador(idPrestador);
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 2));
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.MUNICIPIO_PRESTADOR_SERVICO, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.MUNICIPIO_PRESTADOR_SERVICO)) {
                        municipioNome = content.get(line).split(" - ")[0];
                        AvailableCities availableCities = AvailableCities.getCity(municipioNome);
                        if (availableCities != null) {
                            nfse.setMunicipio(
                                    new MunicipioEntity(
                                            availableCities.getCityCode(),
                                            availableCities.getName(),
                                            availableCities.getUf(),
                                            null));
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId()) && StringUtils.hasLength(municipioNome)) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.TOMADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.TOMADOR_SERVICO)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > THRESHOLD_COMPARISON) {
                        String idTomador = content.get(line + 3).replaceAll("[^0-9]", "");
                        estabelecimento.setId(idTomador);
                        nfse.setEstabelecimento(idTomador);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(DANFSeDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DISCRIMINACAO_SERVICOS)) {
                nfse.setDescricao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_TOTAL_NOTA)) {
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(DANFSeDictionary.TOTAIS_APROXIMADO_TRIBUTOS, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_SERVICO)) {
                        nfse.setValorServico(convertValueToDouble(normalizeString(content.get(line + 4))));
                        indexVisited.add(line + 4);
                    } else if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_LIQUIDO_NOTA, normalizeString(content.get(line))) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_LIQUIDO_NOTA)) {
                        nfse.setValorNota(convertValueToDouble(normalizeString(content.get(line + 2))));
                        indexVisited.add(line + 2);
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_SERVICO_MUNICIPAL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_SERVICO_MUNICIPAL)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_SERVICO_NACIONAL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_SERVICO_NACIONAL)) {
                nfse.setServico(normalizedContent.split(" ")[0]);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.IR)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }

            if (normalizedContent.contains(DANFSeDictionary.ORDEM_COMPRA)) {
                int startIndexCompra = normalizedContent.indexOf("compra") + "compra".length();
                int endIndexCompra = normalizedContent.indexOf("linha") - 1;
                String ordemCompra = endIndexCompra < 0 ? normalizedContent.substring(startIndexCompra) : normalizedContent.substring(startIndexCompra, endIndexCompra);
                nfse.setOrdemServico(ordemCompra);

                if (normalizedContent.contains("linha")) {
                    String linha = getLinha(normalizedContent);
                    nfse.setOrdemServicoLinha(linha);
                }
            }
        }
        return isInvoice;
    }

    private static String getLinha(String text) {
        int startIndexLinha = text.indexOf(DANFSeDictionary.ORDEM_COMPRA_LINHA) + DANFSeDictionary.ORDEM_COMPRA_LINHA.length();
        String resultLinha1 = text.substring(startIndexLinha);
        String resultLinha2 = resultLinha1.replaceAll("[^a-zA-Z0-9 ]", "");
        String resultLinha3 = resultLinha2.replaceAll("^\\s*", "");

        int endIndex = resultLinha3.indexOf(" ");
        return endIndex < 0 ? resultLinha3 : resultLinha3.substring(0,resultLinha3.indexOf(" "));
    }

    @Override
    public void setCity(NFSeEntity nfse) {
    }
}
