package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3538709Dictionary;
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
public class City3538709Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3538709Dictionary.SERIE) && labelVisited.add(City3538709Dictionary.SERIE)) {
                nfse.setSerie(content.get(i).split(": ")[1]);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(content.get(i + 1), dateFormat).atStartOfDay());
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3538709Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (normalizeString(content.get(line)).startsWith(City3538709Dictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line).split(": ")[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (normalizeString(content.get(line)).startsWith(City3538709Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3538709Dictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (normalizeString(content.get(line)).startsWith(City3538709Dictionary.CPF_CNPJ)) {
                        String documentValue = content.get(line).split(": ")[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    } else if (normalizeString(content.get(line)).startsWith(City3538709Dictionary.RAZAO_SOCIAL)) {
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

            if ((TextSimilarityComparator.findSimilarity(City3538709Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3538709Dictionary.ITEM, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 3).split(" ")[1]));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1).split(" ")[1]));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.PIS)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorPis(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.COFINS)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorCofins(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.INSS)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorInss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.IR)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorIrrf(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.CSLL)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorCsll(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.VALOR_TOTAL_DEDUCOES)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorDeducao(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6).replace("%", ""), 4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.VALOR_ISS)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorIss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3538709Dictionary.ENQUADRAMENTO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3538709Dictionary.ENQUADRAMENTO_SERVICO)) {
                String servico = content.get(i + 1).split(" ")[0];
                nfse.setServico(servico);
                nfse.setServicoLC116(servico);
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3538709Dictionary.RECOLHIMENTO) && labelVisited.add(City3538709Dictionary.RECOLHIMENTO)) {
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
                        AvailableCities.PIRACICABA.getCityCode(),
                        AvailableCities.PIRACICABA.getName(),
                        AvailableCities.PIRACICABA.getUf(),
                        null));
    }

}
