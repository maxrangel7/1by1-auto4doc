package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3170206OldDictionary;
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
public class City3170206OldHandler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.RPS_SERIE) && labelVisited.add(City3170206OldDictionary.RPS_SERIE)) {
                String[] strings = content.get(i).split(" ")[1].split("/");
                nfse.setRpsNumero(strings[0]);
                nfse.setRpsSerie(strings[1]);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 3), dateFormat));
                    indexVisited.add(i + 3);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (normalizeString(content.get(line)).startsWith(City3170206OldDictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line).split(": ")[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (normalizeString(content.get(line)).startsWith(City3170206OldDictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (normalizeString(content.get(line)).startsWith(City3170206OldDictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line).split(": ")[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    } else if (normalizeString(content.get(line)).startsWith(City3170206OldDictionary.RAZAO_SOCIAL)) {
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

            if ((TextSimilarityComparator.findSimilarity(City3170206OldDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.TRIBUTAVEL, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(City3170206OldDictionary.VALOR_TOTAL_NOTA) && labelVisited.add(City3170206OldDictionary.VALOR_TOTAL_NOTA)) {
                String[] lineContent = normalizedContent.split(" ");
                nfse.setValorServico(convertValueToDouble(lineContent[lineContent.length - 1]));
                nfse.setValorNota(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.PIS) && labelVisited.add(City3170206OldDictionary.PIS)) {
                String[] lineContent = content.get(i + 5).split(" ");
                nfse.setValorPis(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.COFINS) && labelVisited.add(City3170206OldDictionary.COFINS)) {
                String[] lineContent = content.get(i + 5).split(" ");
                nfse.setValorCofins(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.INSS) && labelVisited.add(City3170206OldDictionary.INSS)) {
                String[] lineContent = content.get(i + 5).split(" ");
                nfse.setValorInss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.IR) && labelVisited.add(City3170206OldDictionary.IR)) {
                String[] lineContent = content.get(i + 5).split(" ");
                nfse.setValorIrrf(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.CSLL) && labelVisited.add(City3170206OldDictionary.CSLL)) {
                String[] lineContent = content.get(i + 5).split(" ");
                nfse.setValorCsll(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.VALOR_TOTAL_DEDUCOES)) {
                String[] lineContent = content.get(i + 4).split(" ");
                nfse.setValorDeducao(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4).replace("%", ""), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3170206OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3170206OldDictionary.VALOR_ISS)) {
                String[] lineContent = content.get(i + 4).split(" ");
                nfse.setValorIss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 4);
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.SERVICO) && labelVisited.add(City3170206OldDictionary.SERVICO)) {
                String servico = content.get(i).split(" ")[1];
                nfse.setServico(servico);
                nfse.setServicoLC116(servico);
                continue;
            }

            if (normalizedContent.startsWith(City3170206OldDictionary.RECOLHIMENTO) && labelVisited.add(City3170206OldDictionary.RECOLHIMENTO)) {
                String[] strings = content.get(i).split(":");
                if (strings[1].strip().equalsIgnoreCase("sem retenção")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.UBERLANDIA.getCityCode(),
                        AvailableCities.UBERLANDIA.getName(),
                        AvailableCities.UBERLANDIA.getUf(),
                        null));
    }

}
