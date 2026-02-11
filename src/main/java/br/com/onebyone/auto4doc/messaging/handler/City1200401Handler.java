package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City1200401Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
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
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City1200401Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);

        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MM/yyyy HH:mm")
                .toFormatter(brazilLocale);

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(City1200401Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City1200401Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City1200401Dictionary.NUMERO_NOTA) && labelVisited.add(City1200401Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 4;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String stringDhEmissao = content.get(line);
                    if (dateValidator.isValid(stringDhEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDhEmissao, dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }



            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1200401Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1200401Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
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

            // Extract DISCRIMINACAO_SERVICOS and SERVICO
            if ((TextSimilarityComparator.findSimilarity(City1200401Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while ((!(normalizeString(content.get(line)).startsWith(City1200401Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))))  {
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

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i - 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                    indexVisited.add(i - 1);
                } else {
                    nfse.setServico(getCodigoServico(content.get(i - 2)));
                    nfse.setServicoLC116(getCodigoServico(content.get(i - 2)));
                    indexVisited.add(i - 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.CONFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.CONFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.ISS_RETIDO)) {
                if (convertValueToDouble(content.get(i + 5)) > 0 ) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1200401Dictionary.VALOR_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1200401Dictionary.VALOR_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City1200401Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City1200401Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(normalizedContent.split(":")[1].trim());
            }

        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.RIO_BRANCO.getCityCode(),
                        AvailableCities.RIO_BRANCO.getName(),
                        AvailableCities.RIO_BRANCO.getUf(),
                        null));
    }
}
