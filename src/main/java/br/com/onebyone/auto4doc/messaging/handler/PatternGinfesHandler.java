package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.PatternGinfesDictionary;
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
public class PatternGinfesHandler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.DATA_HORA_EMISSAO)) {
                // Get invoice number
                nfse.setNumeroNota(content.get(i - 1));

                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                String normalizedString = normalizeString(content.get(line));
                while (!(normalizedString.contains(PatternGinfesDictionary.TOMADOR_SERVICOS))) {
                    if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RAZAO_SOCIAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 1));
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CNPJ_CPF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.CNPJ_CPF)) {
                        String text = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(text);
                        nfse.setPrestador(text);
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.MUNICIPIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.MUNICIPIO)) {
                        String text = normalizeString(content.get(line + 1));
                        for (AvailableCities city : AvailableCities.values()) {
                            if (text.contains(normalizeString(city.getName()))) {
                                nfse.setMunicipio(
                                        new MunicipioEntity(
                                                city.getCityCode(),
                                                city.getName(),
                                                city.getUf(),
                                                null));
                            }
                        }
                    }
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                    normalizedString = normalizeString(content.get(line));
                }
                continue;
            }

            if (normalizedContent.contains(PatternGinfesDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                String normalizedString = normalizeString(content.get(line));
                while (!(normalizedString.contains(PatternGinfesDictionary.DISCRIMINACAO_SERVICOS))) {
                    if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RAZAO_SOCIAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 1));
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CNPJ_CPF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.CNPJ_CPF)) {
                        String text = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(text);
                        nfse.setEstabelecimento(text);
                    }
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.VALOR_TOTAL_DEDUCOES)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.VALOR_ISS)) {
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.RPS)) {
                nfse.setRpsNumero(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.SERVICO)) {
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
