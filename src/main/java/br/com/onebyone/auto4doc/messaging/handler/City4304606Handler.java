package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4304606Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4303905Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4304606Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.NUMERO_SERIE_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.NUMERO_SERIE_NOTA)) {
                if (convertValueToDouble(content.get(i + 1)) > 0) {
                    nfse.setNumeroNota(content.get(i + 1));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 1);
                } else {
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.NUMERO_SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.NUMERO_SERIE_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.COMPETENCIA, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                if (content.get(i + 1).contains("SECRETARIA")) {
                    if (content.get(i + 2).contains("/")) {
                        nfse.setRpsNumero(content.get(i + 2).split("/")[0]);
                        nfse.setRpsSerie(content.get(i + 2).split("/")[1]);
                        indexVisited.add(i + 2);
                    } else {
                        nfse.setRpsNumero(content.get(i + 2).split(" ")[0]);
                        nfse.setRpsSerie(content.get(i + 2).split(" ")[1]);
                        indexVisited.add(i + 2);
                    }
                } else {
                    if (content.get(i + 1).contains("/")) {
                        nfse.setRpsNumero(content.get(i + 1).split("/")[0]);
                        nfse.setRpsSerie(content.get(i + 1).split("/")[1]);
                        indexVisited.add(i + 1);
                    } else {
                        nfse.setRpsNumero(content.get(i + 1).split(" ")[0]);
                        nfse.setRpsSerie(content.get(i + 1).split(" ")[1]);
                        indexVisited.add(i + 1);
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4304606Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City4304606Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.ISS_RETIDO)) {
                if (content.get(i + 4).equals("Prestador de Serviço")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4304606Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City4304606Dictionary.RAZAO_SOCIAL)) {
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

            if ((TextSimilarityComparator.findSimilarity(City4304606Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4304606Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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
                if (content.get(i + 11).contains(".")) {
                    nfse.setServico(content.get(i + 11));
                    nfse.setServicoLC116(content.get(i + 11));
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 12), 8));
                } else {
                    nfse.setServico(content.get(i + 10));
                    nfse.setServicoLC116(content.get(i + 10));
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 11), 8));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4304606Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4304606Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.IR) && labelVisited.add(City4304606Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.PIS) && labelVisited.add(City4304606Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.COFINS) && labelVisited.add(City4304606Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.INSS) && labelVisited.add(City4304606Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.PCC) && labelVisited.add(City4304606Dictionary.PCC)) {
                nfse.setValorPcc(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.IBS) && labelVisited.add(City4304606Dictionary.IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.IBS_2) && labelVisited.add(City4304606Dictionary.IBS_2)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.CBS) && labelVisited.add(City4304606Dictionary.CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split(": ")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City4304606Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(normalizedContent.split(": ")[1]);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CANOAS.getCityCode(),
                        AvailableCities.CANOAS.getName(),
                        AvailableCities.CANOAS.getUf(),
                        null));
    }
}
