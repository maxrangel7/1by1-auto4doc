package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.*;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4211009Handler implements CityHandler {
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

            if (normalizedContent.startsWith(City4211009Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City4211009Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }
            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.NUMERO_RPS)) {
                if (content.get(i + 2).contains("PREFEITURA")) {
                    double numero = convertValueToDouble(content.get(i + 4));
                    if (numero == 0) continue;
                    nfse.setRpsNumero(content.get(i + 3));
                    indexVisited.add(i + 3);
                    continue;
                }
                double numero = convertValueToDouble(content.get(i + 3));
                if (numero == 0) continue;
                nfse.setRpsNumero(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).contains("PREFEITURA")) {
                    if (content.get(i + 3).matches(".*\\d.*")) {
                        if (content.get(i + 3).contains("-")) {
                            String[] numeroSerie = content.get(i + 3).split("-");
                            nfse.setNumeroNota(numeroSerie[0]);
                            nfse.setSerie(numeroSerie[1]);
                            indexVisited.add(i + 3);
                        } else {
                            String[] numeroSerie = content.get(i + 3).split(" ");
                            if (numeroSerie.length > 1) {
                                nfse.setNumeroNota(numeroSerie[0]);
                                nfse.setSerie(numeroSerie[1]);
                                indexVisited.add(i + 3);
                            } else {
                                nfse.setNumeroNota(content.get(i + 3));
                                indexVisited.add(i + 3);
                            }
                        }
                    } else {
                        if (content.get(i + 2).contains("-")) {
                            String[] numeroSerie = content.get(i + 2).split("-");
                            nfse.setNumeroNota(numeroSerie[0]);
                            nfse.setSerie(numeroSerie[1]);
                            indexVisited.add(i + 2);
                        } else {
                            String[] numeroSerie = content.get(i + 2).split(" ");
                            if (numeroSerie.length > 1) {
                                nfse.setNumeroNota(numeroSerie[0]);
                                nfse.setSerie(numeroSerie[1]);
                                indexVisited.add(i + 2);
                            } else {
                                nfse.setNumeroNota(content.get(i + 2));
                                indexVisited.add(i + 2);
                            }
                        }
                    }
                    continue;
                } else {
                    if (content.get(i + 2).matches(".*\\d.*")) {
                        if (content.get(i + 2).contains("-")) {
                            String[] numeroSerie = content.get(i + 2).split("-");
                            nfse.setNumeroNota(numeroSerie[0]);
                            nfse.setSerie(numeroSerie[1]);
                            indexVisited.add(i + 2);
                        } else {
                            String[] numeroSerie = content.get(i + 2).split(" ");
                            if (numeroSerie.length > 1) {
                                nfse.setNumeroNota(numeroSerie[0]);
                                nfse.setSerie(numeroSerie[1]);
                                indexVisited.add(i + 2);
                            } else {
                                nfse.setNumeroNota(content.get(i + 2));
                                indexVisited.add(i + 2);
                            }

                        }
                    } else {
                        if (content.get(i + 1).contains("-")) {
                            String[] numeroSerie = content.get(i + 1).split("-");
                            nfse.setNumeroNota(numeroSerie[0]);
                            nfse.setSerie(numeroSerie[1]);
                            indexVisited.add(i + 1);
                        } else {
                            String[] numeroSerie = content.get(i + 1).split(" ");
                            if (numeroSerie.length > 1) {
                                nfse.setNumeroNota(numeroSerie[0]);
                                nfse.setSerie(numeroSerie[1]);
                                indexVisited.add(i + 1);
                            } else {
                                nfse.setNumeroNota(content.get(i + 1));
                                indexVisited.add(i + 1);
                            }
                        }
                    }
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4211009Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City4211009Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1].trim());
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

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4211009Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City4211009Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(":")[1].trim());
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

            if ((TextSimilarityComparator.findSimilarity(City4211009Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.DESCRICAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4211009Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 10).split("x")[1]));
                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.FORMA_PAGAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.FORMA_PAGAMENTO)) {
                if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.PIS, normalizeString(content.get(i + 8))) > THRESHOLD_COMPARISON) continue;
                nfse.setFormaPagamento(content.get(i + 8).replaceAll("[^A-Za-zÀ ]", "").trim());
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City4211009Dictionary.VALOR_SERVICO) && labelVisited.add(City4211009Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent.split("=")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City4211009Dictionary.VALOR_LIQUIDO) && labelVisited.add(City4211009Dictionary.VALOR_LIQUIDO)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split("=")[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4211009Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4211009Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.MONDAI.getCityCode(),
                        AvailableCities.MONDAI.getName(),
                        AvailableCities.MONDAI.getUf(),
                        null));
    }
}
