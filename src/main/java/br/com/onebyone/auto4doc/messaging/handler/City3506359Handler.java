package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3506359Dictionary;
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
public class City3506359Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City3506359Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3506359Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                        indexVisited.add(i + 2);
                    } else {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                        indexVisited.add(i + 1);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON ) continue;
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON ) continue;
                nfse.setRpsNumero(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3506359Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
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

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3506359Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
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

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3506359Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3506359Dictionary.CODIGO_SERVICO))) {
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

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.CODIGO_SERVICO)) {
                String codigoServico = content.get(i + 1).split("/")[0];
                nfse.setServico(getCodigoServico(codigoServico).trim());
                nfse.setServicoLC116(getCodigoServico(codigoServico).trim());
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.COFINS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.IR, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.IR)) {
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.INSS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.CSLL, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.CSLL)) {
                if (content.get(i + 1).contains("Detalhamento de Valores")) continue;
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.ISS_RETIDO)) {
                if ("() Sim (X) Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("N");
                } else if ("(X) Sim () Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }

//            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_IBS)) {
//                nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
//                indexVisited.add(i + 1);
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_CBS)) {
//                nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
//                indexVisited.add(i + 1);
//                continue;
//            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3506359Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3506359Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.BERTIOGA.getCityCode(),
                        AvailableCities.BERTIOGA.getName(),
                        AvailableCities.BERTIOGA.getUf(),
                        null));
    }
}

