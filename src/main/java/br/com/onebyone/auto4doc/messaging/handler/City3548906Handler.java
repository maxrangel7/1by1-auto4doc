package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3548906Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.*;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertShortMonthName;

@Slf4j
public class City3548906Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateTimeFormatter = new DateTimeFormatterBuilder()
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

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2).replaceAll("\\s+",""));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.SERIE_NOTA) && labelVisited.add(City3548906Dictionary.SERIE_NOTA)) {
                String[] strings = normalizedContent.split(" ");
                nfse.setSerie(strings[1]);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 2).replaceAll("\\s+",""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.DATA_HORA_EMISSAO)) {
                if (content.get(i + 2).contains("-")) {
                    try {
                        String date = content.get(i + 2);
                        date = convertShortMonthName(date.split("-")[0]);
                        String hour = content.get(i + 2).split("-")[1];
                        String stringDate = date + " " + hour;
                        nfse.setDhEmissao(LocalDateTime.parse(stringDate, dateTimeFormatter));
                        indexVisited.add(i + 2);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    continue;
                }
                try {
                    String date = content.get(i + 2);
                    date = convertShortMonthName(date.substring(0, 11));
                    String hour = content.get(i + 2).substring(12, 20);
                    String stringDate = date + " " + hour;
                    nfse.setDhEmissao(LocalDateTime.parse(stringDate, dateTimeFormatter));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548906Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3548906Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3548906Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3548906Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1].replaceAll("^\\s+", ""));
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

            if ((TextSimilarityComparator.findSimilarity(City3548906Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3548906Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (normalizedContent.startsWith(City3548906Dictionary.VALOR_TOTAL_NOTA)) {
                String[] strings = normalizedContent.split(" = ");
                nfse.setValorServico(convertValueToDouble(strings[1]));
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.PIS) && labelVisited.add(City3548906Dictionary.PIS)) {
                if (content.get(i + 5).equals("(R$)")) {
                    nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.COFINS) && labelVisited.add(City3548906Dictionary.COFINS)) {
                if (content.get(i + 5).equals("(R$)")) {
                    nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.INSS) && labelVisited.add(City3548906Dictionary.INSS)) {
                if (content.get(i + 5).equals("(R$)")) {
                    nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.IR) && labelVisited.add(City3548906Dictionary.IR)) {
                if (content.get(i + 5).equals("(R$)")) {
                    nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.CSLL) && labelVisited.add(City3548906Dictionary.CSLL)) {
                if (content.get(i + 5).equals("(R$)")) {
                    nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548906Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548906Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.VALOR_ISS) && labelVisited.add(City3548906Dictionary.VALOR_ISS)) {
                if (content.get(i + 6).equals("(R$)")) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 7);
                    continue;
                }
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City3548906Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (content.get(i + 6).equals("(R$)")) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 7)));
                    indexVisited.add(i + 7);
                    continue;
                }
                nfse.setValorNota(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3548906Dictionary.ISS_RETIDO)) {
                if (normalizedContent.contains("prestador")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (normalizedContent.contains(City3548906Dictionary.SERVICO)) {
                String codigoServico = normalizedContent.split("ativ. servico")[1];
                nfse.setServico(getCodigoServico(codigoServico));
                nfse.setServicoLC116(getCodigoServico(codigoServico));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_CARLOS.getCityCode(),
                        AvailableCities.SAO_CARLOS.getName(),
                        AvailableCities.SAO_CARLOS.getUf(),
                        null));
    }
}
