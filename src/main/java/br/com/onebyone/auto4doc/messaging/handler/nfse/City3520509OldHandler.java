package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3520509OldDictionary;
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
public class City3520509OldHandler implements CityHandler{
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

            if (normalizedContent.startsWith(City3520509OldDictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3520509OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 3));
                nfse.setCancelada("N");
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.DATA_HORA_EMISSAO)) {
                nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 3), dateFormat));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.contains(City3520509OldDictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.TOMADOR_SERVICOS_LIMITE, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.contains(City3520509OldDictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3520509OldDictionary.VALOR_ISS) && labelVisited.add(City3520509OldDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.NUMERO_RPS)) {
                if ("Tipo RPS".equals(content.get(i + 2))) continue;
                nfse.setRpsNumero(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.SERIE_RPS)) {
                if ("Tipo RPS".equals(content.get(i + 1))) continue;
                if ("Tipo RPS".equals(content.get(i + 2))) continue;
                nfse.setRpsSerie(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.ISS_RETIDO)) {
                if ("Não".equals(content.get(i + 2))) {
                    nfse.setIssRetido("N");
                } else if ("Sim".equals(content.get(i + 2))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3520509OldDictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3520509OldDictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3520509OldDictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3520509OldDictionary.DESCRICAO_SERVICOS_LIMITE))) {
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
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.INDAIATUBA.getCityCode(),
                        AvailableCities.INDAIATUBA.getName(),
                        AvailableCities.INDAIATUBA.getUf(),
                        null));
    }
}
