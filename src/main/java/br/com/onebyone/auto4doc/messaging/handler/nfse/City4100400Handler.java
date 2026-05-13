package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4100400Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4100400Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.NUMERO_NOTA)) {
                if(NumberUtils.isCreatable(content.get(i + 3))) {
                    nfse.setNumeroNota(content.get(i + 3));
                    nfse.setRpsNumero(content.get(i + 2));
                    indexVisited.add(i + 3);
                } else {
                    nfse.setNumeroNota(content.get(i + 2));
                }
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4100400Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City4100400Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(": ")[1]);
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4100400Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City4100400Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(": ")[1]);
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4100400Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.DESCRICAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4100400Dictionary.RETENCOES_FEDERAIS))) {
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

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City4100400Dictionary.VALOR_SERVICO) && labelVisited.add(City4100400Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent.split("r\\$ ")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City4100400Dictionary.VALOR_LIQUIDO) && labelVisited.add(City4100400Dictionary.VALOR_LIQUIDO)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split("r\\$ ")[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4100400Dictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4100400Dictionary.OUTRAS_INFORMACOES)) {
                int index = i;
                while(index < content.size()) {
                    String[] lineStrings = normalizeString(content.get(index)).split(City4100400Dictionary.ALIQUOTA_ISS);
                    if (lineStrings.length > 1) {
                        nfse.setAliqIss(convertValueToDouble(lineStrings[1].replaceAll("[^0-9]", "")));
                    }
                    indexVisited.add(index);
                    index++;
                }
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ALMIRANTE_TAMANDARE.getCityCode(),
                        AvailableCities.ALMIRANTE_TAMANDARE.getName(),
                        AvailableCities.ALMIRANTE_TAMANDARE.getUf(),
                        null));
    }
}
