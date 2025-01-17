package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3157807Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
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
public class City3157807Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i + 2).split(" ");
                nfse.setNumeroNota(strings[0]);
                nfse.setSerie(strings[1]);
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.CODIGO_VERIFICACAO)) {
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3157807Dictionary.NOTA_FISCAL_SERVICOS))) {
                    if (content.get(line).matches("[A-Z0-9]{4}-[A-Z0-9]{4}")) {
                        nfse.setCodigoVerificacao(content.get(line));
                        break;
                    }
                    line++;
                }
                continue;
            }


            if (normalizedContent.startsWith(City3157807Dictionary.DATA_HORA_EMISSAO)) {
                if (normalizedContent.contains("data da emissao:")) {
                    String[] dataEmissao = normalizedContent.split("data da emissao:");
                    if (dataEmissao.length > 0) {
                        try {
                            nfse.setDhEmissao(LocalDateTime.parse(dataEmissao[1].trim(), dateFormat));
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                        continue;
                    } else {
                        try {
                            nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                            indexVisited.add(i + 1);
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                        continue;
                    }
                } else {
                    String[] dataEmissao = normalizedContent.split("data de emissao");
                    if (dataEmissao.length > 0) {
                        try {
                            nfse.setDhEmissao(LocalDateTime.parse(dataEmissao[1].stripLeading(), dateFormat));
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                        continue;
                    } else {
                        try {
                            nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                            indexVisited.add(i + 1);
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                        continue;
                    }
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3157807Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City3157807Dictionary.RAZAO_SOCIAL)) {
                        String[] prestadorNome = lineContent.split(":");
                        if (prestadorNome.length > 0) {
                            prestador.setNome(prestadorNome[1].trim());
                        } else {
                            prestador.setNome(content.get(i + 1));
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

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3157807Dictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City3157807Dictionary.RAZAO_SOCIAL)) {
                        String[] tomadorNome = lineContent.split(":");
                        if (tomadorNome.length > 0) {
                            estabelecimento.setNome(tomadorNome[1].trim());
                        } else {
                            estabelecimento.setNome(content.get(i + 1));
                        }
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

            if ((TextSimilarityComparator.findSimilarity(City3157807Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3157807Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.SERVICO_LC116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3157807Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3157807Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.VALOR_TOTAL_DEDUCOES) && labelVisited.add(City3157807Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (normalizeString(content.get(i + 4)).startsWith(City3157807Dictionary.VALOR_TOTAL_NOTA)) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.ALIQUOTA_ISSQN) && labelVisited.add(City3157807Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6),4));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.VALOR_ISS) && labelVisited.add(City3157807Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3157807Dictionary.VALOR_TOTAL_NOTA) && labelVisited.add(City3157807Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.contains(City3157807Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (normalizedContent.contains(":")) {
                    String[] strings = normalizedContent.split(":");
                    nfse.setValorNota(convertValueToDouble(strings[1].trim()));
                    continue;
                }
                String[] strings = normalizedContent.split("nota");
                nfse.setValorNota(convertValueToDouble(strings[1].trim()));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SANTA_LUZIA.getCityCode(),
                        AvailableCities.SANTA_LUZIA.getName(),
                        AvailableCities.SANTA_LUZIA.getUf(),
                        null));
    }
}
