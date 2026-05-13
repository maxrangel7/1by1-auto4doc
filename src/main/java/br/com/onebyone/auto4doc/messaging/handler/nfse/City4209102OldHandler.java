package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4209102OldDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4209102OldHandler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter =
                new DateTimeFormatterBuilder().parseCaseInsensitive()
                        .appendPattern("dd/MM/yyyy HH:mm")
                        .toFormatter();

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1).replaceAll("\\s+",""));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.RPS)) {
                String[] strings = content.get(i).split(" ");
                nfse.setRpsNumero(strings[4]);
                // Remove special characters
                nfse.setRpsSerie(strings[6].replaceAll("[-+.^:,]",""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.CODIGO_VERIFICACAO)) {
                String codigoVerificacao = content.get(i + 1) + content.get(i + 2);
                nfse.setCodigoVerificacao(codigoVerificacao);
                indexVisited.add(i + 1);
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateTimeFormatter));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 17;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.CPF_CNPJ, lineContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.CPF_CNPJ)) {
                        String cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                        indexVisited.add(line + 1);
                    } else if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.RAZAO_SOCIAL_PRESTADOR, lineContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.RAZAO_SOCIAL_PRESTADOR)) {
                        prestador.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.RAZAO_SOCIAL_TOMADOR, lineContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.RAZAO_SOCIAL_TOMADOR)) {
                        estabelecimento.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    } else if (lineContent.startsWith(City4209102OldDictionary.CPF_CNPJ)) {
                        String cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                        indexVisited.add(line + 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4209102OldDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4209102OldDictionary.VALOR_TOTAL_NOTA))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line)).append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.VALOR_TOTAL_NOTA)) {
                String[] strings = normalizedContent.split("r\\$");
                double vlr = convertValueToDouble(strings[1]);
                nfse.setValorServico(vlr);
                nfse.setValorNota(vlr);
                continue;
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4209102OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4209102OldDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City4209102OldDictionary.SERVICO)) {
                nfse.setServico(normalizedContent.split(" ")[3]);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.JOINVILLE.getCityCode(),
                        AvailableCities.JOINVILLE.getName(),
                        AvailableCities.JOINVILLE.getUf(),
                        null));
    }
}
