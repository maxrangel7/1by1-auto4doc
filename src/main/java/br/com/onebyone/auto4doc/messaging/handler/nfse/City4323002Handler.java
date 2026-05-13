package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4323002Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4323002Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter =
                new DateTimeFormatterBuilder().parseCaseInsensitive()
                        .appendPattern("dd/MM/yyyy")
                        .toFormatter();

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(City4323002Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City4323002Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).contains("Rua")) {
                    prestador.setNome(content.get(i - 1));
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                } else {
                    prestador.setNome(content.get(i + 1));
                    nfse.setNumeroNota(content.get(i + 3));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 3);
                }
                continue;
            }

            if (normalizedContent.startsWith(City4323002Dictionary.CPF_CNPJ_PRESTADOR)) {
                int numberOfLines = i + 3;
                for (int line = i; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);

                        indexVisited.add(line);

                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(content.get(i + 6), dateTimeFormatter).atStartOfDay());
                    indexVisited.add(i + 6);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4323002Dictionary.TOMADOR_SERVICOS_LIMITE, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City4323002Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 1));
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

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4323002Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4323002Dictionary.CODIGO_SERVICO))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line)).append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setAliqIss(convertValueToDouble(content.get(i + 7)));
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 2));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.ISS_RETIDO)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4323002Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4323002Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City4323002Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City4323002Dictionary.RETENCOES)) {
                String retencoes = content.get(i);
                String[] valoresRetencoes = retencoes.split(";");

                for (String valor : valoresRetencoes) {
                    valor = valor.trim(); // Remove espaços em branco ao redor
                    if (valor.equals("Retenções:")) {
                        valor = content.get(i + 2);
                        valoresRetencoes = valor.split(";");

                        if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL")) {
                            if (!valoresRetencoes[2].contains("R$")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL -", "").trim()));
                            } else if (!valoresRetencoes[2].contains("-")) {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL R$", "").trim()));
                            } else {
                                nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL - R$", "").trim()));
                            }
                        }

                        break;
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
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.VIAMAO.getCityCode(),
                        AvailableCities.VIAMAO.getName(),
                        AvailableCities.VIAMAO.getUf(),
                        null));
    }
}
