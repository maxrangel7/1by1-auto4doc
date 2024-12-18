package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3301702Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3301702Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        nfse.setSerie("NFS-e");

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.PRESTADOR_SERVICOS)) {
                nfse.setNumeroNota(content.get(i - 1));
                nfse.setCancelada("N");
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3301702Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.DATA_HORA_EMISSAO, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        int numberOfLines = line + 2;
                        DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                        for (int linha = line + 1; linha <= numberOfLines; linha++) {
                            String stringDhEmissao = content.get(linha);
                            if (content.get(linha).matches(".*[A-Za-z].*")) {
                                prestador.setNome(content.get(linha));
                                indexVisited.add(linha);
                            }
                            if (dateValidator.isValid(stringDhEmissao)) {
                                nfse.setDhEmissao(LocalDateTime.parse(stringDhEmissao, dateFormat));
                                indexVisited.add(linha);
                            }

                            if (StringUtils.hasLength(prestador.getNome()) && nfse.getDhEmissao() != null) {
                                break;
                            }
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.CODIGO_VERIFICACAO, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        while (!(lineContent.startsWith(City3301702Dictionary.CPF_CNPJ_PRESTADOR))) {
                            if (lineContent.matches("[A-Za-z0-9]{9}")) {
                                nfse.setCodigoVerificacao(content.get(line));
                                break;
                            }
                            line++;
                            lineContent = normalizeString(content.get(line));
                        }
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

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.SERIE_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsSerie(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3301702Dictionary.INTERMEDIARIO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City3301702Dictionary.RAZAO_SOCIAL)) {
                        if (content.get(line).contains(":")) {
                            estabelecimento.setNome(content.get(line).split(": ")[1]);
                        } else {
                            estabelecimento.setNome(content.get(line).split("Social")[1].trim());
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

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).contains(City3301702Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 5));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.ALIQUOTA_ISS)) {
                if (content.get(i + 5).contains(",")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 5));
                if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.VALOR_SERVICO_NOTA, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) {
                    codigoServico = getCodigoServico(content.get(i + 4));
                    nfse.setServicoLC116(codigoServico);
                } else {
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.ISS_RETIDO)) {
                if (content.get(i + 7).equals("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3301702Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3301702Dictionary.VALOR_LIQUIDO_NOTA)) {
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
                        AvailableCities.DUQUE_DE_CAXIAS.getCityCode(),
                        AvailableCities.DUQUE_DE_CAXIAS.getName(),
                        AvailableCities.DUQUE_DE_CAXIAS.getUf(),
                        null));
    }
}
