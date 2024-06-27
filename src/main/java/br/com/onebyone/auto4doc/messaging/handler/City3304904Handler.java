package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3304904Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3304904Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3304904Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i).split(":")[1].stripLeading());
                continue;
            }

            if (normalizedContent.startsWith(City3304904Dictionary.DATA_HORA_EMISSAO)) {
                String dataEmissao = normalizedContent.split(":")[1].stripLeading();
                try {
                    nfse.setDhEmissao(LocalDate.parse(dataEmissao, dateFormat).atStartOfDay());
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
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

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (normalizedString.startsWith(City3304904Dictionary.CPF_CNPJ)) {
                        String cpfCnpj = normalizedString.split(":")[1].replaceAll("[^0-9]", "");
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                    } else if (normalizedString.startsWith(City3304904Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1].stripLeading());
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 14;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (normalizedString.startsWith(City3304904Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(":")[1].stripLeading());
                    } else if (normalizedString.startsWith(City3304904Dictionary.CPF_CNPJ)) {
                        String cpfCnpj = normalizedString.split(":")[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3304904Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3304904Dictionary.VALOR_BRUTO_NOTA, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.VALOR_BRUTO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.VALOR_BRUTO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6),4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304904Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }


            if ((TextSimilarityComparator.findSimilarity(City3304904Dictionary.ENQUADRAMENTO_SERVICO, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3304904Dictionary.ENQUADRAMENTO_SERVICO)) {
                int line = i + 1;
                String servicoLC116;
                while (!(TextSimilarityComparator.findSimilarity(City3304904Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    String normalizedLine = normalizeString(content.get(line));
                    // Get LC 116
                    if (normalizedLine.startsWith(City3304904Dictionary.SERVICO)) {
                        nfse.setServico(normalizedLine.split(" ")[1]);
                    }

                    // Get LC 116
                    if (normalizedLine.contains(City3304904Dictionary.SERVICO_LC116)) {
                        servicoLC116 = extractLC116(normalizedLine);
                        if (servicoLC116 != null) {
                            nfse.setServicoLC116(servicoLC116);
                            break;
                        }
                    }

                    indexVisited.add(line);
                    line++;
                }
                continue;
            }

            if (normalizedContent.startsWith(City3304904Dictionary.ISS_RETIDO)) {
                if (normalizedContent.contains("prestador")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
            }

        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_GONCALO.getCityCode(),
                        AvailableCities.SAO_GONCALO.getName(),
                        AvailableCities.SAO_GONCALO.getUf(),
                        null));
    }

    private String extractLC116(String text) {
        String[] patterns = {
                "\\(lc 116 item (.*?)\\)"
        };

        String result = null;
        for (String pattern : patterns) {
            Pattern p = Pattern.compile(pattern);
            Matcher m = p.matcher(text);
            if (m.find()) {
                result = m.group(1).replaceAll("\\s+$", "");
                break;
            }
        }
        return result;
    }
}
