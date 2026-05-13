package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City5103403OldDictionary;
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
public class City5103403OldHandler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City5103403OldDictionary.RPS)) {
                nfse.setRpsNumero(normalizedContent.split(":")[1].replaceAll("[^0-9]", ""));
                continue;
            }

            if (normalizedContent.startsWith(City5103403OldDictionary.RPS_SERIE)) {
                nfse.setRpsSerie(normalizedContent.split(":")[1].replaceAll("[^0-9]", ""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 10;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.PRESTADOR_CPF_CNPJ, normalizeString) > THRESHOLD_COMPARISON) {
                        String cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                    }  else if (normalizeString.startsWith(City5103403OldDictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        if (strings.length > 1) {
                            prestador.setNome(strings[1]);
                        } else {
                            prestador.setNome(content.get(line + 1));
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City5103403OldDictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        if (strings.length > 1) {
                            estabelecimento.setNome(strings[1]);
                        } else {
                            estabelecimento.setNome(content.get(line + 1));
                        }
                    } else if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.TOMADOR_CPF_CNPJ, normalizeString) > THRESHOLD_COMPARISON) {
                        String cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5103403OldDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City5103403OldDictionary.VALOR_TOTAL_NOTA))) {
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

            if (normalizedContent.startsWith(City5103403OldDictionary.VALOR_TOTAL_NOTA)) {
                double valor = convertValueToDouble(normalizedContent.split("=")[1]);
                nfse.setValorNota(valor);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.VALOR_SERVICO)) {
                double valor = convertValueToDouble(content.get(i + 10));
                nfse.setValorServico(valor);
                indexVisited.add(i + 10);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 10),4));
                indexVisited.add(i + 10);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 10)));
                indexVisited.add(i + 10);
            }

            if (TextSimilarityComparator.findSimilarity(City5103403OldDictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403OldDictionary.DEDUCOES)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 10)));
                indexVisited.add(i + 10);
            }

            if (normalizedContent.startsWith(City5103403OldDictionary.ISS_RETIDO)) {
                // Remove white-space from the beginning
                if (normalizedContent.split(":")[1].replaceAll("^\\s+", "").equals("nao")){
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
            }

            if (normalizedContent.startsWith(City5103403OldDictionary.SERVICO)) {
                // Remove white-space from the beginning
                String servico = normalizedContent.split(":")[1].replaceAll("^\\s+", "").substring(0,4);
                nfse.setServico(servico);
                nfse.setServicoLC116(servico);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CUIABA.getCityCode(),
                        AvailableCities.CUIABA.getName(),
                        AvailableCities.CUIABA.getUf(),
                        null));
    }
}
