package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City1100023Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3523107Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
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
public class City3523107Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        prestador.setNome(content.get(0));

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City3523107Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.NUMERO_RPS)) {
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 5))) continue;
                nfse.setRpsNumero(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.NUMERO_NOTA)) {
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 4))) {
                    nfse.setNumeroNota(content.get(i + 3));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setNumeroNota(content.get(i + 4));
                nfse.setCancelada("N");
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.DATA_HORA_EMISSAO)) {
                int line = i + 1;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                try {
                    while (!(normalizeString(content.get(line)).startsWith(City3523107Dictionary.CPF_CNPJ))) {
                        if (dateValidator.isValid(content.get(line))) {
                            nfse.setDhEmissao(LocalDate.parse(content.get(line), dateFormat).atStartOfDay());
                            indexVisited.add(line);
                        }

                        line++;
                    }

                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.CODIGO_VERIFICACAO)) {
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 2))) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    prestador.setNome(content.get(i + 4));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 4));
                prestador.setNome(content.get(i + 5));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3523107Dictionary.CPF_CNPJ)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3523107Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.TOMADOR_SERVICOS)) {
                estabelecimento.setNome(content.get(i + 1));
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).contains(City3523107Dictionary.DESCRICAO_SERVICOS))) {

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

            if (normalizedContent.contains(City3523107Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).startsWith(City3523107Dictionary.OBSERVACAO))) {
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

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.ISS_SEM_RETENCAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.ISS_SEM_RETENCAO)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                nfse.setIssRetido("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.ISS_RETIDO)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                double issRetido = convertValueToDouble(content.get(i + 2));
                if (issRetido > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 16)));
                indexVisited.add(i + 16);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3523107Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3523107Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ITAQUAQUECETUBA.getCityCode(),
                        AvailableCities.ITAQUAQUECETUBA.getName(),
                        AvailableCities.ITAQUAQUECETUBA.getUf(),
                        null));
    }
}
