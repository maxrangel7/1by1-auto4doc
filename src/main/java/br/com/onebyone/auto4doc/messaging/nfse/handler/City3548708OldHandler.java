package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.City3548708OldDictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class City3548708OldHandler implements CityHandler {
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

            if (normalizedContent.startsWith(City3548708OldDictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3548708OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).contains("SECRETARIA")) {
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                } else {
                    nfse.setNumeroNota(content.get(i + 1));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 1);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.RPS)) {
                if (content.get(i + 1).contains("Local")) continue;
                nfse.setRpsNumero(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.CODIGO_VERIFICACAO)) {
                int index = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3548708OldDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3548708OldDictionary.SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.COFINS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.IR, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.IR)) {
                if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.INSS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.CSLL, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.CSLL)) {
                if (content.get(i + 1).contains("Detalhamento de Valores")) continue;
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.VALOR_TOTAL_DEDUCOES)) {
                if (content.get(i + 1).contains("Desconto")) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                } else {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.ISS_RETIDO)) {
                if (content.get(i + 1).equals("() Sim (X) Não")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 1).equals("(X) Sim () Não")) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548708OldDictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548708OldDictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
            }

        }

        //if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_BERNARDO_CAMPO.getCityCode(),
                        AvailableCities.SAO_BERNARDO_CAMPO.getName(),
                        AvailableCities.SAO_BERNARDO_CAMPO.getUf(),
                        null));
    }

}
