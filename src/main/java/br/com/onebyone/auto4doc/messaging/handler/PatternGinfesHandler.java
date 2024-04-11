package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3513801Dictionary;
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
                int index = i + 1;
                if (content.get(index).equals("Competência")) {
                    index = index + 2;
                }
                nfse.setCodigoVerificacao(content.get(index));
                indexVisited.add(index);
                continue;
            }

            if (normalizedContent.contains(PatternGinfesDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                String normalizedString = normalizeString(content.get(line));
                while (!(normalizedString.contains(PatternGinfesDictionary.TOMADOR_SERVICOS))) {
                    if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 1));
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CNPJ_CPF, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.CNPJ_CPF)) {
                        String text = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(text);
                        nfse.setPrestador(text);
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.MUNICIPIO, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.MUNICIPIO)) {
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
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId()) && nfse.getMunicipio() != null) {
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
                    if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    } else if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.CNPJ_CPF, normalizedString) > THRESHOLD_COMPARISON) {
                        String text = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(text);
                        nfse.setEstabelecimento(text);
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
                int index = i + 1;
                if (content.get(index).equals("R$")) {
                    indexVisited.add(index);
                    index = index + 1;
                }
                nfse.setValorNota(convertValueToDouble(content.get(index)));
                indexVisited.add(index);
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
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.VALOR_ISS)) {
                int index = i + 1;
                if (content.get(index).equals("R$")) {
                    indexVisited.add(index);
                    index = index + 1;
                }
                nfse.setValorIss(convertValueToDouble(content.get(index)));
                indexVisited.add(index);
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.RPS)) {
                String documentValue = normalizeString(content.get(i + 1));
                // Quando a nota não tem número da rps, podem vir em seguida LOCAO_PRESTACAO ou NFSE_SUBSTITUIDA.
                // Deve-se desconsiderar.
                if ((TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.LOCAO_PRESTACAO, documentValue) > THRESHOLD_COMPARISON) || (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.NFSE_SUBSTITUIDA, documentValue) > THRESHOLD_COMPARISON)){
                    continue;
                }
                nfse.setRpsNumero(documentValue);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.SERVICO)) {
                String[] strings = content.get(i + 1).split("/");
                nfse.setServico(strings[0].replaceAll("\\s+",""));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(PatternGinfesDictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(PatternGinfesDictionary.ISS_RETIDO)) {
                try {
                    if (convertValueToDouble(content.get(i + 1)) > 0) nfse.setIssRetido("S");
                } catch (Exception e) {
                    log.error(e.getMessage());
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
    }

}
