package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4205803Dictionary;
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
public class City4205803Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (normalizedContent.startsWith(City4205803Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4205803Dictionary.CPF_CNPJ_PRESTADOR)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.DATA_HORA_EMISSAO)) {
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4205803Dictionary.TOMADOR_SERVICOS))) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDate.parse(content.get(line), dateFormat).atStartOfDay());
                        indexVisited.add(line);
                        break;
                    }
                    indexVisited.add(line);
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).contains(City4205803Dictionary.DESCRICAO_SERVICOS))) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);
                            estabelecimento.setNome(content.get(line - 1));
                            cnpjExtracted = true;
                        }
                    }
                    indexVisited.add(line);
                    line++;

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 8));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.ALIQUOTA_ISS)) {
                String aliquota = content.get(i + 8);
                nfse.setAliqIss(convertValueToDouble(aliquota, 4));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4205803Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                nfse.setIssRetido("N");
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_ISS_RETIDO)) {
                double vlrIssRetido = convertValueToDouble(content.get(i + 5));
                if (vlrIssRetido > 0 ) {
                    nfse.setValorIss(vlrIssRetido);
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 5);
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_TOTAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_TOTAL)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.GARUVA.getCityCode(),
                        AvailableCities.GARUVA.getName(),
                        AvailableCities.GARUVA.getUf(),
                        null));
    }
}
