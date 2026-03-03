package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3548807Dictionary;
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
public class City3548807Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
                if (content.get(index).equals("Competência")) {
                    index = index + 2;
                }
                if (content.get(index + 1).equals("Competência")) {
                    index = index + 3;
                }
                if (content.get(index + 2).equals("Competência")) {
                    index = index + 4;
                }
                nfse.setCodigoVerificacao(content.get(index));
                indexVisited.add(index);
                continue;
            }

            if (normalizedContent.contains(City3548807Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548807Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.RAZAO_SOCIAL)) {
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

            if (normalizedContent.contains(City3548807Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548807Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    }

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

            if ((TextSimilarityComparator.findSimilarity(City3548807Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3548807Dictionary.SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.VALOR_LIQUIDO_NOTA)) {
                int index = i + 1;
                if (content.get(index).equals("R$")) {
                    indexVisited.add(index);
                    index = index + 1;
                }
                nfse.setValorNota(convertValueToDouble(content.get(index)));
                indexVisited.add(index);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.VALOR_ISS)) {
                int index = i + 1;
                if (content.get(index).equals("R$")) {
                    indexVisited.add(index);
                    index = index + 1;
                }
                nfse.setValorIss(convertValueToDouble(content.get(index)));
                indexVisited.add(index);
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.RPS)) {
                String documentValue = normalizeString(content.get(i + 1));
                // Quando a nota não tem número da rps, podem vir em seguida LOCAO_PRESTACAO ou NFSE_SUBSTITUIDA.
                // Deve-se desconsiderar.
                if ((TextSimilarityComparator.findSimilarity(City3548807Dictionary.LOCAO_PRESTACAO, documentValue) > THRESHOLD_COMPARISON) || (TextSimilarityComparator.findSimilarity(City3548807Dictionary.NFSE_SUBSTITUIDA, documentValue) > THRESHOLD_COMPARISON)){
                    continue;
                }
                nfse.setRpsNumero(documentValue);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.SERVICO)) {
                String strings = content.get(i + 1).split("/")[0];
                nfse.setServico(getCodigoServico(strings));
                nfse.setServicoLC116(getCodigoServico(strings));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.ISS_RETIDO)) {
                if (convertValueToDouble(content.get(i + 1)) > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
                continue;
            }

//            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.IBS)) {
//                nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
//                indexVisited.add(i + 1);
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(City3548807Dictionary.CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548807Dictionary.CBS)) {
//                nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
//                indexVisited.add(i + 1);
//            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_CAETANO_SUL.getCityCode(),
                        AvailableCities.SAO_CAETANO_SUL.getName(),
                        AvailableCities.SAO_CAETANO_SUL.getUf(),
                        null));
    }

}
