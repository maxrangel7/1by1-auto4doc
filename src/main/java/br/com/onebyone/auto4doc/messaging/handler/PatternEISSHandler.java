package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.PatternEISSDictionary;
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
public class PatternEISSHandler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.DATA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.DATA_EMISSAO)) {
                try {
                    String localDateTime = content.get(i + 4) + " " + content.get(i + 5) ;

                    nfse.setDhEmissao(LocalDateTime.parse(localDateTime, dateFormat));
                    indexVisited.add(i + 4);
                    indexVisited.add(i + 5);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.PRESTADOR_SERVICOS)) {
                prestador.setNome(content.get(i + 1));

                AvailableCities availableCities =
                        AvailableCities.getCity(normalizeString(content.get(i + 5).split(" ")[2]));
                if (availableCities != null) {
                    nfse.setMunicipio(
                            new MunicipioEntity(
                                    availableCities.getCityCode(),
                                    availableCities.getName(),
                                    availableCities.getUf(),
                                    null));
                }

                int numberOfLines = i + 10;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (normalizeString(content.get(line)).startsWith(PatternEISSDictionary.CNPJ_CPF)) {
                        String[] strings = content.get(line).split(" ");
                        String documentValue = strings[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 16;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    estabelecimento.setNome(content.get(line + 1));
                    if (normalizeString(content.get(line)).startsWith(PatternEISSDictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line + 2).replaceAll("[^0-9]", "");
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

            if ((TextSimilarityComparator.findSimilarity(PatternEISSDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(PatternEISSDictionary.DISCRIMINACAO_SERVICOS_LIMITE, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.VALOR_SERVICO)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.VALOR_TOTAL_DEDUCOES)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.VALOR_ISS)) {
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.RPS)) {
                nfse.setRpsNumero(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.RPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.RPS_SERIE)) {
                nfse.setRpsSerie(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternEISSDictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternEISSDictionary.SERVICO)) {
                nfse.setServico(content.get(i + 6));
                indexVisited.add(i + 6);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
    }

}
