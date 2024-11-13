package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City4208450Dictionary;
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
public class City4208450Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        // DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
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

            if (normalizedContent.startsWith(City4208450Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City4208450Dictionary.CPF_CNPJ_PRESTADOR)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.DATA_HORA_EMISSAO, normalizeString(content.get(i + 7))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDate.parse(content.get(line), dateFormat).atStartOfDay());
                        indexVisited.add(line);
                        break;
                    }
                    indexVisited.add(line);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.TOMADOR_SERVICOS)) {
                String tomador = null;
                String tomadorNome = null;

                int numberOfLines = i + 21;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (tomadorNome == null) {
                        if (content.get(line).length() >= 30){
                            tomadorNome = content.get(line);
                            estabelecimento.setNome(tomadorNome);
                        }
                    }

                    if (tomador == null) {
                        tomador = getCnpj(content.get(line));
                        estabelecimento.setId(tomador);
                        nfse.setEstabelecimento(tomador);
                    }
                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 7));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.ALIQUOTA_ISS)) {
                String aliquota = content.get(i + 7);
                aliquota = aliquota.substring(0, 6);
                nfse.setAliqIss(convertValueToDouble(aliquota, 4));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4208450Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.VALOR_TOTAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.VALOR_TOTAL)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4208450Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4208450Dictionary.CODIGO_SERVICO_LC_116)) {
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
                        AvailableCities.ITAPOA.getCityCode(),
                        AvailableCities.ITAPOA.getName(),
                        AvailableCities.ITAPOA.getUf(),
                        null));
    }
}
