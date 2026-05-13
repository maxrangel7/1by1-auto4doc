package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4108304Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4108304Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);

        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MM/yyyy 'as' HH:mm:ss")
                .toFormatter(brazilLocale);
        //DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy 'as' HH:mm:ss");

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.SERIE_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.DATA_HORA_EMISSAO)) {
                DateValidatorUsingDateTimeFormatter validatorUsingDateTimeFormatter =
                        new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line < i + 3; line++) {
                    String stringDataHoraEmissao = normalizeString(content.get(line));
                    if (validatorUsingDateTimeFormatter.isValid(stringDataHoraEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDataHoraEmissao, dateFormat));
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3507506Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City4108304Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        prestador.setNome(strings[1].replaceAll("^\\s+", ""));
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

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4108304Dictionary.TOMADOR_SERVICOS_LIMITE, normalizedContent) < THRESHOLD_COMPARISON) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City4108304Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1]);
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

            if ((TextSimilarityComparator.findSimilarity(City4108304Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4108304Dictionary.IR))) {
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

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 7),2));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.DEDUCOES)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.ISS_RETIDO)) {
                double valor = convertValueToDouble(content.get(i + 6));
                if (valor > 0){
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                nfse.setServico(codigoServico);
                nfse.setServicoLC116(codigoServico);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4108304Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4108304Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.FOZ_IGUACU.getCityCode(),
                        AvailableCities.FOZ_IGUACU.getName(),
                        AvailableCities.FOZ_IGUACU.getUf(),
                        null));
    }
}
