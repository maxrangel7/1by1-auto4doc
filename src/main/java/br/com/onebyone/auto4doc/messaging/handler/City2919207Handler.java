package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2919207Dictionary;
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
public class City2919207Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.DATA_HORA_EMISSAO)) {
                String stringDateTime = content.get(i + 2) + " " + content.get(i + 3);
                indexVisited.add(i + 2);
                indexVisited.add(i + 3);
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(stringDateTime, dateFormat));
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 2;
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

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 13;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (normalizeString(content.get(line)).startsWith(City2919207Dictionary.CPF_CNPJ)) {
                        String[] strings = content.get(line).split(":");
                        String documentValue = strings[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 11;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    } else if (normalizeString(content.get(line)).startsWith(City2919207Dictionary.CPF_CNPJ)) {
                        if (content.get(line).contains(":")) {
                            String[] strings = content.get(line).split(":");
                                if (strings.length > 1) {
                                    String documentValue = strings[1].replaceAll("[^0-9]", "");
                                    estabelecimento.setId(documentValue);
                                    nfse.setEstabelecimento(documentValue);
                                } else {
                                    String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
                                    estabelecimento.setId(documentValue);
                                    nfse.setEstabelecimento(documentValue);
                                }
                        } else {
                            String[] strings = content.get(line).split(" ");
                            if (strings.length > 1) {
                                String documentValue = strings[1].replaceAll("[^0-9]", "");
                                estabelecimento.setId(documentValue);
                                nfse.setEstabelecimento(documentValue);
                            } else {
                                String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
                                estabelecimento.setId(documentValue);
                                nfse.setEstabelecimento(documentValue);
                            }
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2919207Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City2919207Dictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if ((TextSimilarityComparator.findSimilarity(City2919207Dictionary.VALOR_TOTAL_NOTA, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2919207Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.VALOR_TOTAL_DEDUCOES)) {
                try {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.ALIQUOTA_ISSQN)) {
                if (normalizeString(content.get(i + 5)).startsWith("nao")) {
                    continue;
                }
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.VALOR_ISS)) {
                if (normalizeString(content.get(i + 5)).startsWith("retencao")) {
                    continue;
                }
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (normalizedContent.startsWith(City2919207Dictionary.SERVICO) && labelVisited.add(City2919207Dictionary.SERVICO)) {
                String[] strings = content.get(i + 1).split(" ");
                nfse.setServico(strings[0]);
                //nfse.setServicoLC116(strings[0]);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2919207Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2919207Dictionary.ISS_RETIDO)) {
                int index = i + 5;
                if (normalizeString(content.get(index)).startsWith("pis")) index= index - 2;

                if (normalizeString(content.get(index)).startsWith("sim")) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(index);
            }
        }

        //if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.LAURO_FREITAS.getCityCode(),
                        AvailableCities.LAURO_FREITAS.getName(),
                        AvailableCities.LAURO_FREITAS.getUf(),
                        null));
    }
}
