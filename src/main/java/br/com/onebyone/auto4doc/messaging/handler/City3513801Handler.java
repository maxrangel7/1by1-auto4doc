package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3513801Dictionary;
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
public class City3513801Handler implements CityHandler{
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

            //if (normalizedContent.contains(City3513801Dictionary.NOTA_FISCAL_SERVICOS)) {
            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.DATA_HORA_EMISSAO)) {
                int index = i + 1;
                //String[] strings = content.get(index).split(" ");
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(index), dateFormat));
                    indexVisited.add(index);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
                int index = i + 3;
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

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 6;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).startsWith(City3513801Dictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    } else if (content.get(line).startsWith(City3513801Dictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3513801Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3513801Dictionary.SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.INSS)) {
                indexVisited.add(i);
                if (normalizeString(content.get(i + 1)).equals(City3513801Dictionary.CSLL)) {
                    continue;
                }
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_TOTAL_DEDUCOES)) {
                indexVisited.add(i);
                try {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.ALIQUOTA_ISSQN)) {
                indexVisited.add(i);
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.VALOR_ISS)) {
                indexVisited.add(i);
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
            }


            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.RPS)) {
                indexVisited.add(i);
                String documentValue = content.get(i + 1);
                // Quando não tem número da rps vem em seguida o local de prestação. Devemos desconsiderar
                if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.LOCAO_PRESTACAO, ConvertValues.normalizeString(documentValue)) > THRESHOLD_COMPARISON) {
                    continue;
                }
                nfse.setRpsNumero(documentValue);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.SERVICO)) {
                String[] strings = content.get(i + 1).split(" ");
                nfse.setServico(strings[0]);
                nfse.setServicoLC116(nfse.getServico());
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3513801Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513801Dictionary.ISS_RETIDO)) {
                indexVisited.add(i);
                try {
                    if (convertValueToDouble(content.get(i + 1)) > 0) nfse.setIssRetido("S");
                } catch (Exception e) {
                    log.error(e.getMessage());
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
            }

        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.DIADEMA.getCityCode(),
                        AvailableCities.DIADEMA.getName(),
                        AvailableCities.DIADEMA.getUf(),
                        null));
    }
}
