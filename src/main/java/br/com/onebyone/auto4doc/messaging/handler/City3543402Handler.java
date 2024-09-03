package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3543402Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3543402Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }
            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.SERIE_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i + 5).split(" ")[1]);
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 17;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.DATA_HORA_EMISSAO, lineContent) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line - 1));
                        indexVisited.add(line - 1);
                        nfse.setDhEmissao(LocalDate.parse(content.get(line + 2), dateFormat).atStartOfDay());
                        indexVisited.add(line + 2);
                    } else if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.CODIGO_VERIFICACAO,lineContent) > THRESHOLD_COMPARISON) {
                        int index = line + 3;
                        while (index < content.size()) {
                            if (content.get(index).matches("\\S*")) {
                                nfse.setCodigoVerificacao(content.get(index));
                                indexVisited.add(index);
                                break;
                            }
                            index++;
                        }
                    } else if (lineContent.contains(City3543402Dictionary.CPF_CNPJ_PRESTADOR))  {
                        String[] strings = lineContent.split(City3543402Dictionary.CPF_CNPJ_PRESTADOR);
                        String cpfCnpj;
                        if (strings.length > 1) {
                            cpfCnpj =  strings[1].replaceAll("[^0-9]", "");
                        } else {
                            cpfCnpj = content.get(line + 2).replaceAll("[^0-9]", "");
                            indexVisited.add(line + 1);
                        }
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                        indexVisited.add(line + 2);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.NUMERO_RPS)) {
                nfse.setRpsNumero(content.get(i + 4));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 17;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));
                    if (lineContent.startsWith(City3543402Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        String nome;
                        if (strings.length > 1) {
                            nome =  strings[1].replaceAll("^\\s+", "");
                        } else {
                            nome = content.get(line + 1).replaceAll("^\\s+", "");
                            indexVisited.add(line + 1);
                        }
                        estabelecimento.setNome(nome);
                    } else if (lineContent.startsWith(City3543402Dictionary.CPF_CNPJ_TOMADOR)) {
                        String regexString = " ";
                        if (content.get(line).contains(":")) regexString = ":";
                        String[] strings = content.get(line).split(regexString);
                        String cpfCnpj;
                        if (strings.length > 1) {
                            cpfCnpj =  strings[1].replaceAll("[^0-9]", "");
                        } else {
                            cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                            indexVisited.add(line + 1);
                        }
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                        indexVisited.add(line);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3543402Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3543402Dictionary.DETALHAMENTO_TRIBUTOS))) {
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

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.CODIGO_SERVICO)) {
                String regexString = " ";
                if (content.get(i + 5).contains("-"))  regexString = "-";

                nfse.setServico(content.get(i + 5).split(regexString )[0].stripLeading());
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.CODIGO_SERVICO_LC_116)) {
                nfse.setServicoLC116(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.ISS_RETIDO)) {
                if ("Não".equals(content.get(i + 7))) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3543402Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3543402Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.RIBEIRAO_PRETO.getCityCode(),
                        AvailableCities.RIBEIRAO_PRETO.getName(),
                        AvailableCities.RIBEIRAO_PRETO.getUf(),
                        null));
    }
}
