package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City1501402Dictionary;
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
public class City1501402Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City1501402Dictionary.NUMERO_NOTA)) {
                String[] strings = normalizedContent.split("n: :");
                nfse.setNumeroNota(strings[1]);
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City1501402Dictionary.RAZAO_SOCIAL)) {
                        String prestadorName = content.get(line).split(":")[1];
                        prestador.setNome(prestadorName);
                    } else if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.CPF_CNPJ_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String prestadorId = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(prestadorId);
                        nfse.setPrestador(prestadorId);
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 13;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City1501402Dictionary.RAZAO_SOCIAL)) {
                        String estabelecimentoName = content.get(line).split(":")[1];
                        estabelecimento.setNome(estabelecimentoName);
                    } else if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.CPF_CNPJ_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String estabelecimentoId = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(estabelecimentoId);
                        nfse.setEstabelecimento(estabelecimentoId);
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City1501402Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City1501402Dictionary.TRIBUTAVEL))) {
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

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City1501402Dictionary.VALOR_TOTAL_NOTA)) {
                String valorNota = normalizedContent.split("=")[1];
                nfse.setValorServico(convertValueToDouble(valorNota));
                nfse.setValorNota(convertValueToDouble(valorNota));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.ALIQUOTA_ISSQN)) {
                if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.COMPETENCIA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.COMPETENCIA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402Dictionary.CODIGO_SERVICO)) {
                nfse.setServico(content.get(i + 1).replaceAll("[^0-9]", ""));
                nfse.setServicoLC116(content.get(i + 3).replaceAll("[^0-9]", ""));
                indexVisited.add(i + 1);
                indexVisited.add(i + 3);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.BELEM.getCityCode(),
                        AvailableCities.BELEM.getName(),
                        AvailableCities.BELEM.getUf(),
                        null));
    }
}
