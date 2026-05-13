package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4105805Dictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4105805Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);

        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MM/yyyy HH:mm")
                .toFormatter(brazilLocale);

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        // Extract prestador nome
        String nomePrestador = content.get(0);
        if (normalizeString(nomePrestador).startsWith(City4105805Dictionary.NUMERO_NOTA)) {
            prestador.setNome(content.get(1));
        } else {
            prestador.setNome(content.get(0));
        }

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                continue;
            }

            if (normalizedContent.startsWith(City4105805Dictionary.CPF_CNPJ_PRESTADOR)) {
                int numberOfLines = i + 2;
                for (int line = i; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);

                        indexVisited.add(line);

                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City4105805Dictionary.NUMERO_NOTA)) {
                int numberOfLines = i + 2;
                for (int line = i; line <= numberOfLines; line++) {
                    if (content.get(line).matches("([0-9]{1,14})")) {
                        nfse.setNumeroNota(content.get(line));
                        nfse.setSerie("NFS-e");
                        nfse.setCancelada("N");

                        indexVisited.add(line);

                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1).replaceAll("[^0-9]", ""));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dataHoraString = content.get(i + 2)
                            .replace(",", "")
                            .replace(".", "");

                    nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4105805Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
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

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.ALIQUOTA_ISS)) {
                if (content.get(i + 9).contains("%")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 9), 0));
                    indexVisited.add(i + 9);
                } else if (content.get(i + 10).contains("%")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 10), 0));
                    indexVisited.add(i + 10);
                } else if (content.get(i + 11).contains("%")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 11), 0));
                    indexVisited.add(i + 11);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.VALOR_TOTAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.VALOR_TOTAL)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4105805Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.VALOR_ISS)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 3);
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4105805Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4105805Dictionary.ISS_RETIDO)) {
                double valorIssRetido = convertValueToDouble(content.get(i + 5));
                if (valorIssRetido > 0) {
                    nfse.setIssRetido("S");
                    nfse.setValorIss(valorIssRetido);
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 5);
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.COLOMBO.getCityCode(),
                        AvailableCities.COLOMBO.getName(),
                        AvailableCities.COLOMBO.getUf(),
                        null));
    }
}
