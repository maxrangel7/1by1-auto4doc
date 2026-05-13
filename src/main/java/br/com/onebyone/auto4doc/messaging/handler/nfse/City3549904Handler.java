package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3549904Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3549904Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (normalizedContent.startsWith(City3549904Dictionary.DATA_HORA_EMISSAO)) {
                if (normalizedContent.endsWith("serie")) {
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                        String[] splitValues;
                        if (content.get(i + 4).contains("/")) {
                            splitValues = content.get(i + 4).split("/");
                        } else {
                            splitValues = content.get(i + 4).split(" ");
                        }
                        nfse.setNumeroNota(splitValues[0].trim());
                        nfse.setSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                        nfse.setCancelada("N");
                        indexVisited.add(i + 4);
                    } else {
                        String[] splitValues;
                        if (content.get(i + 6).contains("/")) {
                            splitValues = content.get(i + 6).split("/");
                        } else {
                            splitValues = content.get(i + 6).split(" ");
                        }
                        nfse.setNumeroNota(splitValues[0].trim());
                        nfse.setSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                        nfse.setCancelada("N");
                        indexVisited.add(i + 6);
                    }
                }

                int numberOfLines = i + 8;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateTimeFormatter);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String stringDhEmissao = content.get(line);
                    if (dateValidator.isValid(stringDhEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDhEmissao, dateTimeFormatter));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.NUMERO_NOTA) && normalizedContent.endsWith("serie")) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    String[] splitValues;
                    if (content.get(i + 4).contains("/")) {
                        splitValues = content.get(i + 4).split("/");
                    } else {
                        splitValues = content.get(i + 4).split(" ");
                    }
                    nfse.setNumeroNota(splitValues[0].trim());
                    nfse.setSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                    nfse.setCancelada("N");
                    indexVisited.add(i + 4);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) {
                    String[] splitValues;
                    if (content.get(i + 5).contains("/")) {
                        splitValues = content.get(i + 5).split("/");
                    } else {
                        splitValues = content.get(i + 5).split(" ");
                    }
                    nfse.setNumeroNota(splitValues[0].trim());
                    nfse.setSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                    nfse.setCancelada("N");
                    indexVisited.add(i + 5);
                    continue;
                }
                String[] splitValues;
                if (content.get(i + 6).contains("/")) {
                    splitValues = content.get(i + 6).split("/");
                } else {
                    splitValues = content.get(i + 6).split(" ");
                }
                nfse.setNumeroNota(splitValues[0].trim());
                nfse.setSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                indexVisited.add(i + 4);
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.RPS)) {
                String[] splitValues;
                if (content.get(i + 6).contains("/")) {
                    splitValues = content.get(i + 6).split("/");
                } else {
                    splitValues = content.get(i + 6).split(" ");
                }
                nfse.setRpsNumero(splitValues[0].trim());
                nfse.setRpsSerie(splitValues.length > 1 ? splitValues[1].trim() : null);
                indexVisited.add(i + 6);
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 4));
                    indexVisited.add(i + 4);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 5));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(TextSimilarityComparator.findSimilarity(City3549904Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    // Extract cnpj
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    // Extract nome/razao social
                    // Nota com logo do prestador dificulta extrair o nome usando City3549904Dictionary.RAZAO_SOCIAL
                    // Alternativa: City3549904Dictionary.PRESTADOR_EMAIL
                    if (normalizeString(content.get(line)).contains(City3549904Dictionary.PRESTADOR_EMAIL)) {
                        String nome;
                        Pattern p = Pattern.compile("(.*?) E-mail");
                        Matcher m = p.matcher(content.get(line));
                        if(m.find()) {
                            nome = m.group(1).stripLeading();
                        } else {
                            nome = content.get(line - 1);
                        }
                        prestador.setNome(nome);
                        indexVisited.add(line);

                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }

                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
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

                    if (lineContent.startsWith(City3549904Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 2));
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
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

            if (normalizedContent.startsWith(City3549904Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                } else {
                    nfse.setServico(getCodigoServico(content.get(i + 1)));
                    nfse.setServicoLC116(getCodigoServico(content.get(i + 1)));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_SERVICO_NOTA)) {
                if (content.get(i + 4).contains("Valor ISSQN")) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;

            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (content.get(i + 3).contains("Valor ISSQN")) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.ALIQUOTA_ISSQN) && labelVisited.add(City3549904Dictionary.ALIQUOTA_ISSQN)) {
                if (normalizedContent.contains("valor issqn")) {
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5), 5) / 10);
                    indexVisited.add(i + 5);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 5) / 10);
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.contains(City3549904Dictionary.VALOR_ISS) && labelVisited.add(City3549904Dictionary.VALOR_ISS)) {
                if (normalizedContent.contains("aliquota")) {
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizeString(content.get(i + 7))) > THRESHOLD_COMPARISON) continue;
                    nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 6);
                    continue;
                }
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
