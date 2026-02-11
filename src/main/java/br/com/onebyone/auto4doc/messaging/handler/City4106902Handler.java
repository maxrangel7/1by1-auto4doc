package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4106902Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4318705Dictionary;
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
public class City4106902Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean valorLiquido = false;
        nfse.setIssRetido("N");

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4106902Dictionary.RPS)) {
                String[] strings = normalizedContent.split(" ");
                nfse.setRpsNumero(strings[2].replaceAll("[^0-9]", ""));
                nfse.setRpsSerie(strings[4].replaceAll("[^0-9]", ""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2).replaceAll("[^0-9]", ""));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.CODIGO_VERIFICACAO)) {
                if (content.get(i + 1).startsWith("RPS")) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (content.get(i + 1).contains(" ")) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    } else {
                        String date = content.get(i + 1).substring(0, 10);
                        String time = content.get(i + 1).substring(10, 18);
                        String dateTime = date + " " + time;
                        nfse.setDhEmissao(LocalDateTime.parse(dateTime, dateFormat));
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4106902Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));
                    if (lineContent.startsWith(City4106902Dictionary.RAZAO_SOCIAL)) {
                        String nome;
                        String[] strings = content.get(line).split(":");
                        if (strings.length > 1) {
                            nome = content.get(line).split(":")[1].replaceAll("^\\s+", "");
                        } else {
                            nome = content.get(line + 1);
                            indexVisited.add(line + 1);
                        }
                        prestador.setNome(nome);
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4106902Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));
                    if (lineContent.contains(City4106902Dictionary.RAZAO_SOCIAL)) {
                        String nome;
                        String[] strings = content.get(line).split(":");
                        if (strings.length > 1) {
                            nome = content.get(line).split(":")[1].replaceAll("^\\s+", "");
                        } else {
                            nome = content.get(line + 1);
                            indexVisited.add(line + 1);
                        }
                        estabelecimento.setNome(nome);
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

            if ((TextSimilarityComparator.findSimilarity(City4106902Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4106902Dictionary.VALOR_TOTAL_NOTA))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line)).append("\n");
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.startsWith(City4106902Dictionary.RETENCOES)) {
                String retencoes = content.get(i);
                String[] valoresRetencoes = retencoes.split("/");

                for (String valor : valoresRetencoes) {
                    valor = valor.trim(); // Remove espaços em branco ao redor
                    if (valor.equals("IR")) {
                        valor = content.get(i + 2);
                        valoresRetencoes = valor.split("/");

                        if (valoresRetencoes.length > 0 && valor.startsWith("R$")) {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[0].replace("R$", "").trim()));
                        }

                        // Identifica e converte o valor de Cofins (segundo valor)
                        if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS")) {
                            if (!valoresRetencoes[1].contains("R$")) {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS - $", "").trim()));
                            } else if (valoresRetencoes[1].contains("-")) {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS - R$", "").trim()));
                            } else {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS R$", "").trim()));
                            }
                        }

                        if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL")) {
                            if (!valoresRetencoes[2].contains("R$")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL -", "").trim()));
                            } else if (!valoresRetencoes[2].contains("-")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL R$", "").trim()));
                            } else {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL - R$", "").trim()));
                            }
                        }

                        if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("PIS")) {
                             if (!valoresRetencoes[3].contains("-")) {
                                 if (valoresRetencoes[3].contains("R$")) {
                                     nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS R$", "").trim()));
                                 } else {
                                     nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS $", "").trim()));
                                 }
                            } else if (valoresRetencoes[3].contains("-")) {
                                 if (!valoresRetencoes[3].contains("R$")) {
                                     nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS -", "").trim()));
                                 } else {
                                     nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS - R$", "").trim()));
                                 }
                            }
                        }

                        break;
                    }

                    if (valoresRetencoes.length > 0 && valor.startsWith("IR")) {
                        if (!valoresRetencoes[0].contains("R$")) {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[0].replace("IR", "").trim()));
                        } else if (valoresRetencoes[0].contains("-"))  {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[0].replace("IR - R$", "").trim()));
                        } else {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[0].replace("IR R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS")) {
                        if (!valoresRetencoes[1].contains("R$")) {
                            if (valoresRetencoes[1].contains("-")) {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS - $", "").trim()));
                            } else {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS $", "").trim()));
                            }
                        } else if (valoresRetencoes[1].contains("-")) {
                            nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS - R$", "").trim()));
                        } else {
                            nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL")) {
                        if (!valoresRetencoes[2].contains("R$")) {
                            if (!valoresRetencoes[2].contains("-")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL", "").trim()));
                            } else {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL -", "").trim()));
                            }
                        } else if (!valoresRetencoes[2].contains("-")) {
                            nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL R$", "").trim()));
                        } else {
                            nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL - R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("PIS")) {
                        if (!valoresRetencoes[3].contains("-")) {
                            if (valoresRetencoes[3].contains("R$")) {
                                nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS R$", "").trim()));
                            } else {
                                nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS $", "").trim()));
                            }
                        } else if (valoresRetencoes[3].contains("-")) {
                            if (!valoresRetencoes[3].contains("R$")) {
                                nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS -", "").trim()));
                            } else {
                                nfse.setValorPis(convertValueToDouble(valoresRetencoes[3].replace("PIS - R$", "").trim()));
                            }
                        }
                    }
                }
            }

            if (normalizedContent.startsWith(City4106902Dictionary.VALOR_LIQUIDO_NOTA)) {
                String[] strings = normalizedContent.split("=");
                double valor = convertValueToDouble(strings[strings.length - 1]);
                nfse.setValorNota(valor);
                valorLiquido = true;
                continue;
            }

            if (normalizedContent.startsWith(City4106902Dictionary.VALOR_TOTAL_NOTA)) {
                if (!valorLiquido) {
                    String[] strings = normalizedContent.split(" ");
                    double valor = convertValueToDouble(strings[strings.length - 1]);
                    nfse.setValorNota(valor);
                    nfse.setValorServico(valor);
                    continue;
                } else {
                    String[] strings = normalizedContent.split(" ");
                    double valor = convertValueToDouble(strings[strings.length - 1]);
                    nfse.setValorServico(valor);
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.CODIGO_SERVICO)) {
                String line = content.get(i + 1).replaceAll("-", ".");
                String codigoServico = getCodigoServico(line);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                } else {
                    line = content.get(i + 1).replaceAll(" - ", ".");
                    codigoServico = getCodigoServico(line);
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    } else if (content.get(i + 1).contains(" - - ")) {
                        line = content.get(i + 1).replaceAll(" - - ", ".");
                        codigoServico = getCodigoServico(line);
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    } else {
                        line = content.get(i + 1).replaceAll(" ", ".");
                        codigoServico = getCodigoServico(line);
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4106902Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4106902Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City4106902Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(normalizedContent.contains("tomador") ? "S" : "N");
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CURITIBA.getCityCode(),
                        AvailableCities.CURITIBA.getName(),
                        AvailableCities.CURITIBA.getUf(),
                        null));
    }
}
