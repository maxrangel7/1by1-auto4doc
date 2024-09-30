package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3549904Dictionary;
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
public class City3549904Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DATA_HORA_EMISSAO)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 4), dateTimeFormatter));
                        indexVisited.add(i + 4);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    continue;
                }
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 6), dateTimeFormatter));
                    indexVisited.add(i + 6);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.NUMERO_NOTA)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    String[] splitValues;
                    if (content.get(i + 4).contains("/")) {
                        splitValues = content.get(i + 4).split("/");
                    } else {
                        splitValues = content.get(i + 4).split(" ");
                    }
                    nfse.setNumeroNota(splitValues[0]);
                    nfse.setSerie(splitValues.length > 1 ? splitValues[1] : null);
                    nfse.setCancelada("N");
                    indexVisited.add(i + 4);
                    continue;
                }
                String[] splitValues;
                if (content.get(i + 6).contains("/")) {
                    splitValues = content.get(i + 6).split("/");
                } else {
                    splitValues = content.get(i + 6).split(" ");
                }
                nfse.setNumeroNota(splitValues[0]);
                nfse.setSerie(splitValues.length > 1 ? splitValues[1] : null);
                nfse.setCancelada("N");
                indexVisited.add(i + 6);
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 4));
                    indexVisited.add(i + 4);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    /*
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CPF_CNPJ, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 2).replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                        indexVisited.add(line + 2);
                    }
                     */

                    // Usa regex para identificar o CNPJ
                    if (content.get(line).matches("([0-9]{2}[\\\\.][0-9]{3}[\\\\.][0-9]{3}[\\\\/][0-9]{4}-?[0-9]{2})")) {
                        String estabelecimentoId = content.get(line).replaceAll("[^0-9]", "");
                        prestador.setId(estabelecimentoId);
                        nfse.setPrestador(estabelecimentoId);
                    }

                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        if (content.get(line + 1).length() > 5) {
                            if (!content.get(line + 2).contains("E-mail:") && !content.get(line + 2).contains("Endereço:")) {
                                prestador.setNome(content.get(line + 1) + " " + content.get(line + 2));
                                indexVisited.add(line + 1);
                                indexVisited.add(line + 2);
                            } else {
                                prestador.setNome(content.get(line + 1));
                                indexVisited.add(line + 1);
                            }
                        } else {
                            if (!content.get(line + 3).contains("E-mail") || !content.get(line + 3).contains("Endereço")) {
                                prestador.setNome(content.get(line + 2) + " " + content.get(line + 3));
                                indexVisited.add(line + 2);
                                indexVisited.add(line + 3);
                            } else {
                                prestador.setNome(content.get(line + 2));
                                indexVisited.add(line + 2);
                            }
                        }
                    }
                    indexVisited.add(line);

                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 16;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CPF_CNPJ, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String document = content.get(line + 2).replaceAll("[^0-9]", "");
                        estabelecimento.setId(document);
                        nfse.setEstabelecimento(document);
                        indexVisited.add(line + 2);
                    } else if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                        indexVisited.add(line + 2);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3549904Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DETALHAMENTO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(City3549904Dictionary.CODIGO_SERVICO) && labelVisited.add(City3549904Dictionary.CODIGO_SERVICO)) {
                nfse.setServico(normalizedContent.split(" ")[1].replaceAll("[^0-9]", ""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.ALIQUOTA_ISSQN)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 5) / 10);
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(convertValueToDouble(content.get(i + 7)) > 0 ? "S" : "N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getCityCode(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getName(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getUf(),
                        null));
    }
}
