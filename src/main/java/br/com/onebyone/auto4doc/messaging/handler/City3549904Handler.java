package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3549904Dictionary;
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
public class City3549904Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.NUMERO_NOTA)) {
                var splitValues = content.get(i + 6).split(" ");
                nfse.setNumeroNota(splitValues[0]);
                nfse.setSerie(splitValues[1]);
                nfse.setCancelada("N");
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 6));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.RPS)) {
                var rpsValues = content.get(i + 6).split(" / ");
                nfse.setRpsNumero(rpsValues[0]);
                nfse.setRpsSerie(rpsValues[1]);
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 6), dateTimeFormatter));
                    indexVisited.add(i + 6);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3549904Dictionary.CPF_CNPJ)) {
                        String document = content.get(line + 2).replaceAll("[^0-9]", "");
                        prestador.setId(document);
                        nfse.setPrestador(document);
                    } else if (lineContent.startsWith(City3549904Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line + 1));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 16;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3549904Dictionary.CPF_CNPJ)) {
                        String document = content.get(line + 2).replaceAll("[^0-9]", "");
                        estabelecimento.setId(document);
                        nfse.setEstabelecimento(document);
                    } else if (lineContent.startsWith(City3549904Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 2));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3549904Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DETALHAMENTO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_TOTAL_NOTA)) {
                double valor = convertValueToDouble(content.get(i + 6));
                nfse.setValorNota(valor);
                nfse.setValorServico(valor);
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3549904Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3549904Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3549904Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
            }

            if (normalizedContent.startsWith(City3549904Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 5) / 10);
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(convertValueToDouble(content.get(i + 7)) > 0 ? "S" : "N");
            }

            if (normalizedContent.startsWith(City3549904Dictionary.SERVICO) && labelVisited.add(City3549904Dictionary.SERVICO)) {
                var serviceLine = normalizedContent.split(" ");
                if(serviceLine.length > 2) {
                    nfse.setServico(normalizedContent.split(" ")[1]);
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
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getCityCode(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getName(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getUf(),
                        null));
    }
}
