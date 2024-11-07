package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3515004Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.*;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertShortMonthName;

@Slf4j
public class City3515004Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);

        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateTimeFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MMMM/yyyy HH:mm:ss")
                .toFormatter(brazilLocale);

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3515004Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3515004Dictionary.RPS)) {
                String[] strings = normalizedContent.split(":");
                if (strings.length > 1) nfse.setRpsNumero(strings[1].replaceAll("\\s+",""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String date;
                    String hour;
                    if (content.get(i + 2).contains("-")) {
                        date = convertShortMonthName(content.get(i + 2).split("-")[0]);
                        hour = content.get(i + 2).split("-")[1];
                    } else {
                        date = convertShortMonthName(content.get(i + 2).substring(0, 11));
                        hour = content.get(i + 2).substring(12, 20);
                    }
                    String stringDate = date + " " + hour;
                    nfse.setDhEmissao(LocalDateTime.parse(stringDate, dateTimeFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 2;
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


            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3515004Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City3515004Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        prestador.setNome(strings[1].replaceAll("^\\s+", ""));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3515004Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3515004Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1].replaceAll("^\\s+", ""));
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

            if ((TextSimilarityComparator.findSimilarity(City3515004Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3515004Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line)).append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.contains(City3515004Dictionary.VALOR_TOTAL_NOTA)) {
                String[] strings = normalizedContent.split(" = ");
                nfse.setValorServico(convertValueToDouble(strings[1]));
                continue;
            }

            //if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.VALOR_LIQUIDO_NOTA)) {
            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.OUTRAS_INFORMACOES)) {
                nfse.setValorNota(convertValueToDouble(content.get(i - 1)));
                indexVisited.add(i - 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }


            if (normalizedContent.startsWith(City3515004Dictionary.BASE_CALCULO)) {
                String[] strings = content.get(i + 6).split(" ");
                if (strings.length > 2) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 7)));
                    nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                } else {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 8)));
                    nfse.setValorIss(convertValueToDouble(content.get(i + 9)));
                }
                continue;
            }

            /*
            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }
             */

            if (normalizedContent.startsWith(City3515004Dictionary.ISS_RETIDO)) {
                if (normalizedContent.contains("prestador")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3515004Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3515004Dictionary.SERVICO)) {
                String[] codigoServico = content.get(i + 1).split("Serviço:");
                String codigo = getCodigoServico(codigoServico[0].split(":")[1]);
                String Servico = codigoServico[1].replaceAll(",", ".");
                nfse.setServico(codigo);
                nfse.setServicoLC116(getCodigoServico(Servico));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.EMBU_ARTES.getCityCode(),
                        AvailableCities.EMBU_ARTES.getName(),
                        AvailableCities.EMBU_ARTES.getUf(),
                        null));
    }
}
