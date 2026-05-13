package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3549805OldDictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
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
public class City3549805OldHandler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.NOTA_SUBSTITUIDA, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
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

            if ((TextSimilarityComparator.findSimilarity(City3549805OldDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3549805OldDictionary.CODIGO_SERVICO))) {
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

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.CODIGO_SERVICO)) {
                String[] strings = content.get(i + 1).split("/");
                nfse.setServico(getCodigoServico(strings[1]));
                nfse.setServicoLC116(getCodigoServico(strings[0]));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.COFINS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.IR, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.IR)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.INSS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.CSLL, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.CSLL)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.DETALHE_VALORES, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.ISS_RETIDO)) {
                if ("( ) Sim (X) Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("N");
                } else if ("(X) Sim ( ) Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549805OldDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549805OldDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }


        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_JOSE_DO_RIO_PRETO.getCityCode(),
                        AvailableCities.SAO_JOSE_DO_RIO_PRETO.getName(),
                        AvailableCities.SAO_JOSE_DO_RIO_PRETO.getUf(),
                        null));
    }
}

