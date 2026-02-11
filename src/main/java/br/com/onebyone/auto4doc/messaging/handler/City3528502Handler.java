package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3528502Dictionary;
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
public class City3528502Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean isIr = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City3528502Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3528502Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i + 1).split("/");
                nfse.setNumeroNota(strings[0].replaceAll("[^0-9]", ""));
                nfse.setSerie(strings[1]);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.DATA_HORA_EMISSAO)) {
                if (normalizeString(content.get(i + 2)).startsWith(City3528502Dictionary.NOTA_FISCAL_SERVICOS)) {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                        indexVisited.add(i + 1);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    continue;
                }

                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
                int index = i + 2;
                while (index < content.size()) {
                    if (content.get(index).matches(".*\\d+.*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (normalizedContent.startsWith(City3528502Dictionary.RPS) && labelVisited.add(City3528502Dictionary.RPS)) {
                if (normalizedContent.contains("serie:")) {
                    String[] rps = normalizedContent.split("serie:");
                    nfse.setRpsNumero(rps[0].replaceAll("[^0-9]", ""));
                    nfse.setRpsSerie(rps[1].split(",")[0].trim());
                    continue;
                }
                String[] rps = normalizedContent.split("serie");
                nfse.setRpsNumero(rps[0].replaceAll("[^0-9]", ""));
                nfse.setRpsSerie(rps[1].split(",")[0].trim());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).equals(City3528502Dictionary.TOMADOR_SERVICOS))) {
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

                    if (lineContent.startsWith(City3528502Dictionary.RAZAO_SOCIAL))  {
                        prestador.setNome(content.get(line).substring(13).trim());
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3528502Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City3528502Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).substring(13).trim());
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

            if ((TextSimilarityComparator.findSimilarity(City3528502Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3528502Dictionary.VALOR_SERVICO))) {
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

            if (normalizedContent.startsWith(City3528502Dictionary.VALOR_SERVICO) && labelVisited.add(City3528502Dictionary.VALOR_SERVICO)) {
                if (normalizedContent.contains(":")) {
                    String[] strings = normalizedContent.split(":");
                    nfse.setValorServico(convertValueToDouble(strings[1]));
                } else {
                    String[] strings = normalizedContent.split("=");
                    nfse.setValorServico(convertValueToDouble(strings[1]));
                }
                continue;
            }

            if (normalizedContent.startsWith(City3528502Dictionary.SERVICO) && labelVisited.add(City3528502Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.ISS_RETIDO)) {
                if (content.get(i + 4).equals("NAO")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 4).equals("SIM")) {
                    nfse.setIssRetido("S");
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.IR)) {
                isIr = true;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.PIS)) {
                int numberOfLines = 7;
                if (isIr) numberOfLines = numberOfLines + 1;
                nfse.setValorPis(convertValueToDouble(content.get(i + numberOfLines)));
                indexVisited.add(i + numberOfLines);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.COFINS)) {
                int numberOfLines = 6;
                if (isIr) numberOfLines = numberOfLines + 1;
                nfse.setValorCofins(convertValueToDouble(content.get(i + numberOfLines)));
                indexVisited.add(i + numberOfLines);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3528502Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3528502Dictionary.CSLL)) {
                int numberOfLines = 5;
                if (isIr) numberOfLines = numberOfLines + 1;
                nfse.setValorCsll(convertValueToDouble(content.get(i + numberOfLines)));
                indexVisited.add(i + numberOfLines);
                continue;
            }

            if (normalizedContent.startsWith(City3528502Dictionary.VALOR_LIQUIDO) && labelVisited.add(City3528502Dictionary.VALOR_LIQUIDO)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split("=")[1]));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.MAIRIPORA.getCityCode(),
                        AvailableCities.MAIRIPORA.getName(),
                        AvailableCities.MAIRIPORA.getUf(),
                        null));
    }
}
