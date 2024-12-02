package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3531704Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.*;

@Slf4j
public class City3531704Handler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (CommonDictionary.NFSE_LABEL.contains(normalizedContent) && labelVisited.add(normalizedContent)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateTimeFormatter));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3531704Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City3531704Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 4));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3531704Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City3531704Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 3));
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3531704Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent.split("no dia")[0])) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3531704Dictionary.IMPOSTO_ISS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(City3531704Dictionary.VALOR_TOTAL_NOTA) && labelVisited.add(City3531704Dictionary.VALOR_TOTAL_NOTA)) {
                double valor = convertValueToDouble(content.get(i + 7).split(" ")[1]);
                nfse.setValorNota(valor);
                nfse.setValorServico(valor);
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3531704Dictionary.PIS) && labelVisited.add(City3531704Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3531704Dictionary.COFINS) && labelVisited.add(City3531704Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3531704Dictionary.INSS) && labelVisited.add(City3531704Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3531704Dictionary.IR) && labelVisited.add(City3531704Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3531704Dictionary.CSLL) && labelVisited.add(City3531704Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City3531704Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3531704Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(content.get(i + 7).equals("Sim") ? "S" : "N");
                indexVisited.add(i + 7);
            }

            if (normalizedContent.startsWith(City3531704Dictionary.CODIGO_SERVICO) && labelVisited.add(City3531704Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 6));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
            }

            if (normalizedContent.startsWith(City3531704Dictionary.LC116) && labelVisited.add(City3531704Dictionary.LC116)) {
                String codigoServico = getCodigoServico(normalizedContent.split("[;:]")[1]);
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
            }
        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ITAPECERICA_DA_SERRA.getCityCode(),
                        AvailableCities.ITAPECERICA_DA_SERRA.getName(),
                        AvailableCities.ITAPECERICA_DA_SERRA.getUf(),
                        null));
    }
}
