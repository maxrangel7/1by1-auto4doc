package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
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
public class City4318705Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
             String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String[] strings = content.get(i + 5).split(" ");
                    String dataHora = strings[0] + " " + strings[2];
                    nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                    indexVisited.add(i + 4);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
                int index = i + 5;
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

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4318705Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City4318705Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1].replaceAll("^\\s+", ""));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4318705Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City4318705Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(":")[1].replaceAll("^\\s+", ""));
                    }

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

            if ((TextSimilarityComparator.findSimilarity(City4318705Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4318705Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City4318705Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.ISS_RETIDO)) {
                double issRetido = convertValueToDouble(content.get(i + 7));
                if (issRetido > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.VALOR_LIQUIDO_NOTA)) {
                double valorNota = convertValueToDouble(content.get(i + 8));
                if (valorNota != 0) {
                    nfse.setValorNota(valorNota);
                    indexVisited.add(i + 8);
                } else {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 9)));
                    indexVisited.add(i + 9);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.ALIQUOTA_ISSQN)) {
                String aliquota = content.get(i + 6);
                if (aliquota.contains("(x)")) {
                    aliquota = aliquota.split("(x)")[1];
                    nfse.setAliqIss(convertValueToDouble(aliquota, 2));
                    indexVisited.add(i + 6);
                    continue;
                } else {
                    aliquota = content.get(i + 7).split("(x)")[1];
                    nfse.setAliqIss(convertValueToDouble(aliquota, 2));
                    indexVisited.add(i + 7);
                    continue;
                }

            }

            if (TextSimilarityComparator.findSimilarity(City4318705Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4318705Dictionary.VALOR_ISS)) {
                if (content.get(i + 2).equals("(-)")) {
                    String valorISS = content.get(i + 7).replaceAll("[^0-9,]", "");
                    nfse.setValorIss(convertValueToDouble(valorISS));
                    indexVisited.add(i + 7);
                    continue;
                }
                String valorISS = content.get(i + 6).replaceAll("[^0-9,]", "");
                nfse.setValorIss(convertValueToDouble(valorISS));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City4318705Dictionary.RETENCOES)) {
                String retencoes = content.get(i + 1);
                String[] valoresRetencoes = retencoes.split(";");

                for (String valor : valoresRetencoes) {
                    valor = valor.trim(); // Remove espaços em branco ao redor
                    if (valor.equals("PIS:")) {
                        valor = content.get(i + 2);
                        valoresRetencoes = valor.split(";");

                        if (valoresRetencoes.length > 0 && valor.startsWith("R$")) {
                            nfse.setValorPis(convertValueToDouble(valoresRetencoes[0].replace("R$", "").trim()));
                        }

                        // Identifica e converte o valor de Cofins (segundo valor)
                        if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS:")) {
                            if (!valoresRetencoes[1].contains("R$")) {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: $", "").trim()));
                            } else {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: R$", "").trim()));
                            }
                        }

                        if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL:")) {
                            if (!valoresRetencoes[2].contains("R$")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL:", "").trim()));
                            } else {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL: R$", "").trim()));
                            }
                        }

                        if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("IRRF:")) {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[3].replace("IRRF: R$", "").trim()));
                        }

                        if (valoresRetencoes.length > 4 && valoresRetencoes[4].contains("INSS:")) {
                            nfse.setValorInss(convertValueToDouble(valoresRetencoes[4].replace("INSS: R$", "").trim()));
                        }
                        break;
                    }

                    if (valoresRetencoes.length > 0 && valor.startsWith("PIS:")) {
                        if (!valoresRetencoes[0].contains("R$")) {
                            nfse.setValorPis(convertValueToDouble(valoresRetencoes[0].replace("PIS:", "").trim()));
                        } else {
                            nfse.setValorPis(convertValueToDouble(valoresRetencoes[0].replace("PIS: R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS:")) {
                        if (!valoresRetencoes[1].contains("R$")) {
                            nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: $", "").trim()));
                        } else {
                            nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL:")) {
                        if (!valoresRetencoes[2].contains("R$")) {
                            nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL:", "").trim()));
                        } else {
                            nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL: R$", "").trim()));
                        }
                    }

                    if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("IRRF:")) {
                        nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[3].replace("IRRF: R$", "").trim()));
                    }

                    if (valoresRetencoes.length > 4 && valoresRetencoes[4].contains("INSS:")) {
                        if (!valoresRetencoes[4].contains("R$")) {
                            nfse.setValorInss(convertValueToDouble(valoresRetencoes[4].replace("INSS:", "").trim()));
                        } else {
                            nfse.setValorInss(convertValueToDouble(valoresRetencoes[4].replace("INSS: R$", "").trim()));
                        }
                    }
                }
            }

        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_LEOPOLDO.getCityCode(),
                        AvailableCities.SAO_LEOPOLDO.getName(),
                        AvailableCities.SAO_LEOPOLDO.getUf(),
                        null));
    }
}
