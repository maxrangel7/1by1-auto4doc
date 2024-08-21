package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3552502Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City5107602Dictionary;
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
public class City5107602Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City5107602Dictionary.RAZAO_SOCIAL_PRESTADOR)) {
                prestador.setNome(normalizedContent.split(":")[1]);
                continue;
            }

            if (normalizedContent.startsWith(City5107602Dictionary.CPF_CNPJ_PRESTADOR)) {
                String documentValue = normalizedContent.replaceAll("[^0-9]", "");
                prestador.setId(documentValue);
                nfse.setPrestador(documentValue);            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.DATA_HORA_EMISSAO)) {
                if (content.get(i + 3).contains("-")) {
                    String[] stringDateTime = content.get(i + 3).split("-");
                    String dateTime = stringDateTime[0] + " " + stringDateTime[1];
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(dateTime, dateFormat));
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    indexVisited.add(i + 3);
                    continue;
                } else {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 3), dateFormat));
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    indexVisited.add(i + 3);
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NFSE_SUBSTITUIDA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.SERIE_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NFSE_SUBSTITUIDA, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NFSE_SUBSTITUIDA, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.NFSE_SUBSTITUIDA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsSerie(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 18;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.CPF_CNPJ_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 4).replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                        indexVisited.add(line + 4);
                    } else if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.ENDERECO, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line - 1));
                        indexVisited.add(line - 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.CODIGO_SERVICO)) {
                if (content.get(i + 2).contains("-")) {
                    nfse.setServico(content.get(i + 2).split("-")[0]);
                    indexVisited.add(i + 2);
                    continue;
                } else {
                    nfse.setServico(content.get(i + 2).replaceAll("[^0-9.]", ""));
                    indexVisited.add(i + 2);
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5107602Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.DESCRICAO_SERVICOS)) {
                indexVisited.add(i);
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City5107602Dictionary.CODIGO_SERVICO_LC_116, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.CODIGO_SERVICO_LC_116)) {
                if (content.get(i + 7).contains("-")) {
                    continue;
                } else {
                    nfse.setServicoLC116(content.get(i + 7));
                    indexVisited.add(i + 7);
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5107602Dictionary.VALOR_SERVICO_NOTA, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5107602Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5107602Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5107602Dictionary.ISS_RETIDO)) {
                if (content.get(i + 6).equals("Não")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 6).equals("Sim")) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 6);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.RONDONOPOLIS.getCityCode(),
                        AvailableCities.RONDONOPOLIS.getName(),
                        AvailableCities.RONDONOPOLIS.getUf(),
                        null));
    }
}
