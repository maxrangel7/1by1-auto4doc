package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3552403Dictionary;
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
public class City3552403Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.NOTA_FISCAL_SERVICOS_1, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.NOTA_FISCAL_SERVICOS_1)) {
                String normalizedSecondLine = normalizeString(content.get(i + 3));
                String normalizedThirdLine = normalizeString(content.get(i + 2));
                isInvoice = TextSimilarityComparator
                        .findSimilarity(City3552403Dictionary.NOTA_FISCAL_SERVICOS_2, normalizedSecondLine) > THRESHOLD_COMPARISON &&
                        TextSimilarityComparator
                                .findSimilarity(City3552403Dictionary.NOTA_FISCAL_SERVICOS_3, normalizedThirdLine) > THRESHOLD_COMPARISON;
                indexVisited.addAll(List.of(i + 3, i + 2));
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 5));
                nfse.setSerie(content.get(i + 7));
                indexVisited.addAll(List.of(i + 5, i + 7));
                continue;
            }

            if (normalizedContent.startsWith(City3552403Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City3552403Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i).substring(City3552403Dictionary.DATA_HORA_EMISSAO.length() + 1), dateFormat));
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City3552403Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City3552403Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City3552403Dictionary.CPF_CNPJ_PRESTADOR)) {
                String cpfCnpj = content.get(i).split(" ")[2].replaceAll("[^0-9]", "");
                prestador.setId(cpfCnpj);
                prestador.setNome(content.get(i - 5));
                nfse.setPrestador(cpfCnpj);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.RAZAO_SOCIAL, normalizedContent) > THRESHOLD_COMPARISON) {
                estabelecimento.setId(content.get(i + 4));
                estabelecimento.setNome(content.get(i + 5));
                nfse.setEstabelecimento(content.get(i + 4));
                indexVisited.addAll(List.of(i + 4, i + 5));
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3552403Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3552403Dictionary.CLASSIFICACAO_SERVICO, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 2).split(" ")[1]));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4).split(" ")[1]));
                indexVisited.add(i + 4);
                continue;
            }

            // TODO não havia esses dados na nota para implementar a extracao

//            if (normalizedContent.startsWith(City3552403Dictionary.PIS) && labelVisited.add(City3552403Dictionary.PIS)) {
//                String[] line = content.get(i).split(" ");
//                if (line[1].length() > 1) {
//                    nfse.setValorPis(convertValueToDouble(line[1].substring(0, line[1].length() - 1)));
//                }
//            }
//
//            if (normalizedContent.startsWith(City3552403Dictionary.COFINS) && labelVisited.add(City3552403Dictionary.PIS)) {
//                String[] line = content.get(i).split(" ");
//                if (line[1].length() > 1) {
//                    nfse.setValorCofins(convertValueToDouble(line[1].substring(0, line[1].length() - 1)));
//                }
//            }
//
//            if (normalizedContent.startsWith(City3552403Dictionary.INSS) && labelVisited.add(City3552403Dictionary.PIS)) {
//                String[] line = content.get(i).split(" ");
//                if (line[1].length() > 1) {
//                    nfse.setValorInss(convertValueToDouble(line[1].substring(0, line[1].length() - 1)));
//                }
//            }
//
//            if (normalizedContent.startsWith(City3552403Dictionary.IR) && labelVisited.add(City3552403Dictionary.PIS)) {
//                String[] line = content.get(i).split(" ");
//                if (line[1].length() > 1) {
//                    nfse.setValorIrrf(convertValueToDouble(line[1].substring(0, line[1].length() - 1)));
//                }
//            }
//
//            if (normalizedContent.startsWith(City3552403Dictionary.CSLL) && labelVisited.add(City3552403Dictionary.PIS)) {
//                String[] line = content.get(i).split(" ");
//                if (line[1].length() > 1) {
//                    nfse.setValorCsll(convertValueToDouble(line[1].substring(0, line[1].length() - 1)));
//                }
//            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 2).split(" ")[1]));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.ALIQUOTA_ISS)) {
                String aliquota = content.get(i + 4);
                nfse.setAliqIss(convertValueToDouble(aliquota, 9));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4).split(" ")[1]));
                nfse.setIssRetido(TextSimilarityComparator.findSimilarity(City3552403Dictionary.ISS, normalizeString(content.get(i + 2))) < THRESHOLD_COMPARISON ? "S" : "N");
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(City3552403Dictionary.CLASSIFICACAO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552403Dictionary.CLASSIFICACAO_SERVICO)) {
                String servico = content.get(i + 1).split(" ")[0];
                nfse.setServico(servico);
                nfse.setServicoLC116(servico);
                indexVisited.add(i + 1);
            }

        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SUMARE.getCityCode(),
                        AvailableCities.SUMARE.getName(),
                        AvailableCities.SUMARE.getUf(),
                        null));
    }
}
