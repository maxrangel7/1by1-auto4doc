package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3530607Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3530607Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();


        boolean isInvoice = false;

        nfse.setIssRetido("N");
        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.NUMERO_RPS)) {
                if (normalizeString(content.get(i + 12)).startsWith(City3530607Dictionary.CPF_CNPJ)) continue;
                DateValidatorUsingDateTimeFormatter validatorUsingDateTimeFormatter = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (validatorUsingDateTimeFormatter.isValid(content.get(i + 5))) continue;
                nfse.setRpsNumero(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.NUMERO_NOTA)) {
                for (int index = i + 1; index < i + 5; index++ ) {
                    String numeroString = getNumeroNota(content.get(index));
                    if (numeroString != null) {
                        nfse.setNumeroNota(numeroString);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.DATA_HORA_EMISSAO)) {
                DateValidatorUsingDateTimeFormatter validatorUsingDateTimeFormatter =
                        new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line < i + 5; line++) {
                    if (validatorUsingDateTimeFormatter.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDate.parse(content.get(line), dateFormat).atStartOfDay());
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.CODIGO_VERIFICACAO)) {
                if (normalizeString(content.get(i + 8)).contains(City3530607Dictionary.CPF_CNPJ)) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    prestador.setNome(content.get(i + 5));

                    int line = i + 1;
                    boolean cnpjExtracted = false;
                    while (!(normalizeString(content.get(line)).startsWith(City3530607Dictionary.CODIGO_SERVICO))) {
                        if (!cnpjExtracted) {
                            String cnpj = getCnpj(content.get(line));
                            if (cnpj != null){
                                cnpj = cnpj.replaceAll("[^0-9]", "");
                                prestador.setId(cnpj);
                                nfse.setPrestador(cnpj);

                                cnpjExtracted = true;
                            }
                        }

                        if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                            break;
                        }
                        line++;
                    }

                    indexVisited.add(i + 3);
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 4));
                    prestador.setNome(content.get(i + 6));
                    indexVisited.add(i + 4);

                    int line = i + 1;
                    boolean cnpjExtracted = false;
                    while (!(normalizeString(content.get(line)).startsWith(City3530607Dictionary.CODIGO_SERVICO))) {
                        if (!cnpjExtracted) {
                            String cnpj = getCnpj(content.get(line));
                            if (cnpj != null){
                                cnpj = cnpj.replaceAll("[^0-9]", "");
                                prestador.setId(cnpj);
                                nfse.setPrestador(cnpj);

                                cnpjExtracted = true;
                            }
                        }

                        if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                            break;
                        }
                        line++;
                    }
                }

                continue;
            }

            if (normalizedContent.startsWith(City3530607Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.TOMADOR_SERVICOS)) {
                estabelecimento.setNome(content.get(i + 1));

                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3530607Dictionary.INTERMEDIARIO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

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

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3530607Dictionary.OBSERVACAO))) {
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

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_SERVICO_NOTA_2, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.VALOR_SERVICO_NOTA_2)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 16)));
                indexVisited.add(i + 16);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.VALOR_LIQUIDO_NOTA, normalizeString(content.get(i - 1))) > THRESHOLD_COMPARISON) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                    indexVisited.add(i + 8);
                } else {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 7);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.ISS_RETIDO)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                nfse.setIssRetido("S");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530607Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530607Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.MOGI_DAS_CRUZES.getCityCode(),
                        AvailableCities.MOGI_DAS_CRUZES.getName(),
                        AvailableCities.MOGI_DAS_CRUZES.getUf(),
                        null));
    }
}
