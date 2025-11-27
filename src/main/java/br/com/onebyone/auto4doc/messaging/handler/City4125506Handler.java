package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4125506Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4125506Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City4125506Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City4125506Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4125506Dictionary.NUMERO_NOTA) && labelVisited.add(City4125506Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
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

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.NUMERO_RPS)) {
                if (content.get(i + 1).contains("-")) {
                    nfse.setRpsNumero(content.get(i + 1).split("-")[0].trim());
                    indexVisited.add(i + 1);
                    continue;
                } else {
                    nfse.setRpsNumero(content.get(i + 1).split(" ")[0]);
                    indexVisited.add(i + 1);
                    continue;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4125506Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.RAZAO_SOCIAL_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4125506Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    }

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

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4125506Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4125506Dictionary.CODIGO_SERVICO))) {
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

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.CODIGO_SERVICO)) {
                String codigoServico = content.get(i + 1).split("/")[0];
                nfse.setServico(getCodigoServico(codigoServico));
                nfse.setServicoLC116(getCodigoServico(codigoServico));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.COFINS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.IR, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.IR)) {
                if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.INSS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.CSLL, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON ) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(City4125506Dictionary.ISS_RETIDO) && labelVisited.add(City4125506Dictionary.ISS_RETIDO)) {
                if ("NÃO".equals(content.get(i + 1))) {
                    nfse.setIssRetido("N");
                } else if ("SIM".equals(content.get(i + 1))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }

            if (normalizedContent.startsWith(City4125506Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City4125506Dictionary.VALOR_LIQUIDO_NOTA)) {
                double valorNota = convertValueToDouble(content.get(i + 1));
                if (valorNota > 0) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                } else {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4125506Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4125506Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_JOSE_DOS_PINHAIS.getCityCode(),
                        AvailableCities.SAO_JOSE_DOS_PINHAIS.getName(),
                        AvailableCities.SAO_JOSE_DOS_PINHAIS.getUf(),
                        null));
    }
}

